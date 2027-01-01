import { Router } from "express";
import { Types } from "mongoose";
import { z } from "zod";
import { JobModel, UserModel, UserSwipeModel } from "../models/index.js";
import { requireAuth, type AuthenticatedRequest } from "../middleware/auth.js";
import { validateBody } from "../middleware/validate.js";
import {
  getActiveJobCountsBySource,
  ingestArbeitnowFeed,
  ingestAtsBoards,
  ingestBucketedAggregators,
  ingestRemotiveFeed,
  markStaleJobsInactive
} from "../services/ingestion/ingestionService.js";
import { scoreJobForUser } from "../services/jobScoring.js";

const router = Router();

const syncSchema = z.object({
  provider: z
    .enum(["all", "ats", "remotive", "arbeitnow", "adzuna", "jsearch"])
    .optional()
    .default("all"),
  limitBoards: z.coerce.number().int().min(1).max(150).optional().default(25),
  maxPerSource: z.coerce.number().int().min(1).max(100).optional().default(25)
});

const swipeSchema = z.object({
  action: z.enum(["like", "skip"])
});

function inferLevelTag(title: string): string {
  const lower = title.toLowerCase();
  if (lower.includes("intern")) return "Internship";
  if (/\b(senior|staff|principal|lead)\b/.test(lower)) return "Senior";
  return "Fresher / 0-2 yr";
}

router.get("/", requireAuth, async (req: AuthenticatedRequest, res, next) => {
  try {
    const userId = req.authUser!.userId;
    const region = typeof req.query.region === "string" ? req.query.region.trim() : "";
    const perk = typeof req.query.perk === "string" ? req.query.perk.trim() : "";
    const jobType = typeof req.query.jobType === "string" ? req.query.jobType.trim() : "";
    const rawSearch = typeof req.query.q === "string"
      ? req.query.q
      : typeof req.query.search === "string"
        ? req.query.search
        : "";
    const queryText = rawSearch.trim();
    const workType = typeof req.query.workType === "string" ? req.query.workType.trim() : "";
    const cvFormat = typeof req.query.cvFormat === "string" ? req.query.cvFormat.trim() : "";
    const limit = Math.min(Math.max(Number(req.query.limit) || 10, 1), 50);
    const offset = Math.max(Number(req.query.offset) || 0, 0);

    const [user, swipes] = await Promise.all([
      UserModel.findById(userId),
      UserSwipeModel.find({ userId }).select("jobId").lean()
    ]);

    if (!user) {
      res.status(404).json({ error: "User not found" });
      return;
    }

    const swipedIds = swipes.map((s) => s.jobId);
    const andClauses: Record<string, unknown>[] = [
      { isActive: true },
      ...(swipedIds.length > 0 ? [{ _id: { $nin: swipedIds } }] : [])
    ];

    if (region && region.toLowerCase() !== "all") {
      andClauses.push({ region: new RegExp(`^${region.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`, "i") });
    }
    if (perk && perk.toLowerCase() !== "all") {
      const safePerk = perk.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      andClauses.push({
        $or: [
          { globalPerk: new RegExp(safePerk, "i") },
          ...(perk.toLowerCase().includes("visa")
            ? [{ globalPerk: /visa/i }, { description: /visa\s*sponsor/i }]
            : [])
        ]
      });
    }
    if (cvFormat && cvFormat.toLowerCase() !== "all") {
      andClauses.push({
        countryFormat: new RegExp(`^${cvFormat.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`, "i")
      });
    }

    const effectiveWorkType = workType && workType.toLowerCase() !== "all" ? workType : "";
    if (effectiveWorkType && effectiveWorkType !== "Both") {
      andClauses.push({ workType: effectiveWorkType });
    }
    if (jobType && jobType.toLowerCase() !== "all") {
      const lowerType = jobType.toLowerCase();
      if (lowerType.includes("intern")) {
        andClauses.push({ workType: "Internships" });
      } else if (lowerType.includes("full")) {
        andClauses.push({ workType: "Full time" });
      } else if (lowerType.includes("fellow")) {
        andClauses.push({
          $or: [{ title: /fellow/i }, { globalPerk: /fellow/i }, { description: /fellowship/i }]
        });
      }
    }

    if (queryText) {
      const safe = queryText.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      andClauses.push({
        $or: [
          { title: new RegExp(safe, "i") },
          { company: new RegExp(safe, "i") },
          { location: new RegExp(safe, "i") },
          { skills: new RegExp(safe, "i") },
          { roles: new RegExp(safe, "i") }
        ]
      });
    }

    const filter: Record<string, unknown> = andClauses.length === 1 ? andClauses[0] : { $and: andClauses };

    // Stream/scan all matching active unswiped jobs (no 250-doc cap so older eligible roles are never dropped)
    const candidates = await JobModel.find(filter)
      .select(
        "title company location region workType roles skills salaryText description sources sourceUrl countryFormat globalPerk postedAt isActive"
      )
      .sort({ postedAt: -1 })
      .lean();

    const scored = candidates
      .map((job) => {
        const result = scoreJobForUser(user, job);
        return { job, scoreResult: result };
      })
      .sort((a, b) => {
        if (a.scoreResult.eligible !== b.scoreResult.eligible) {
          return a.scoreResult.eligible ? -1 : 1;
        }
        return b.scoreResult.score - a.scoreResult.score;
      });

    const eligibleOnly = scored.filter((entry) => entry.scoreResult.eligible);
    const rankedPool = eligibleOnly.length > 0 ? eligibleOnly : scored;
    const page = rankedPool.slice(offset, offset + limit);

    const items = page.map(({ job, scoreResult }) => ({
      id: String(job._id),
      title: job.title,
      company: job.company,
      level: inferLevelTag(job.title),
      type: job.workType === "Internships" ? "Internship" : "Full-time",
      location: job.location,
      regionTag: job.region,
      globalPerk: job.globalPerk,
      countryFormat: job.countryFormat,
      salary: job.salaryText || "Not disclosed",
      source: job.sources[0] || "Direct ATS",
      sources: job.sources,
      sourceUrl: job.sourceUrl,
      skills: job.skills,
      roles: job.roles,
      matchReason: scoreResult.matchPitch,
      matchScore: scoreResult.score,
      fitBand: scoreResult.fitBand,
      eligible: scoreResult.eligible,
      matchedSkills: scoreResult.matchedSkills,
      missingSkills: scoreResult.missingSkills,
      isHiddenJob: job.sources.some((s) => s === "Greenhouse" || s === "Lever" || s === "Ashby"),
      isFeatured: scoreResult.score >= 85,
      isSaved: false,
      totalQuestions: 7
    }));

    res.json({
      items,
      totalJobs: rankedPool.length,
      offset,
      limit
    });
  } catch (err) {
    next(err);
  }
});

router.post(
  "/sync",
  requireAuth,
  validateBody(syncSchema),
  async (req, res, next) => {
    try {
      const { provider, limitBoards, maxPerSource } = req.body as z.infer<typeof syncSchema>;

      let boardsPolled = 0;
      let fetchedCount = 0;
      let insertedCount = 0;
      let mergedCount = 0;
      let skippedCount = 0;
      const errors: string[] = [];

      if (provider === "all" || provider === "ats") {
        const ats = await ingestAtsBoards({
          limitBoards,
          maxJobsPerBoard: maxPerSource
        });
        boardsPolled += ats.boardsPolled;
        fetchedCount += ats.fetchedCount;
        insertedCount += ats.insertedCount;
        mergedCount += ats.mergedCount;
        skippedCount += ats.skippedCount;
        errors.push(...ats.errors);
      }

      if (provider === "all" || provider === "remotive") {
        const remotive = await ingestRemotiveFeed(maxPerSource);
        boardsPolled += remotive.boardsPolled;
        fetchedCount += remotive.fetchedCount;
        insertedCount += remotive.insertedCount;
        mergedCount += remotive.mergedCount;
        skippedCount += remotive.skippedCount;
        errors.push(...remotive.errors);
      }

      if (provider === "all" || provider === "arbeitnow") {
        const arbeitnow = await ingestArbeitnowFeed(maxPerSource);
        boardsPolled += arbeitnow.boardsPolled;
        fetchedCount += arbeitnow.fetchedCount;
        insertedCount += arbeitnow.insertedCount;
        mergedCount += arbeitnow.mergedCount;
        skippedCount += arbeitnow.skippedCount;
        errors.push(...arbeitnow.errors);
      }

      if (provider === "all" || provider === "adzuna" || provider === "jsearch") {
        const agg = await ingestBucketedAggregators({
          provider: provider === "all" ? "both" : provider,
          bucketsPerRun: 2,
          maxJobsPerBucket: Math.min(maxPerSource, 25)
        });
        boardsPolled += agg.boardsPolled;
        fetchedCount += agg.fetchedCount;
        insertedCount += agg.insertedCount;
        mergedCount += agg.mergedCount;
        skippedCount += agg.skippedCount;
        errors.push(...agg.errors);
      }

      const deactivatedStale = await markStaleJobsInactive(30);
      const [totalJobs, countsBySource] = await Promise.all([
        JobModel.countDocuments({ isActive: true }),
        getActiveJobCountsBySource()
      ]);

      res.json({
        status: "ok",
        boardsPolled,
        fetchedCount,
        insertedCount,
        mergedCount,
        skippedCount,
        deactivatedStale,
        totalJobs,
        countsBySource,
        errors
      });
    } catch (err) {
      next(err);
    }
  }
);

router.post(
  "/:id/swipe",
  requireAuth,
  validateBody(swipeSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const rawId = req.params.id;
      const jobIdStr = Array.isArray(rawId) ? rawId[0] : rawId;
      if (!Types.ObjectId.isValid(jobIdStr)) {
        res.status(400).json({ error: "Invalid job id" });
        return;
      }

      const job = await JobModel.findById(jobIdStr).select("_id title company");
      if (!job) {
        res.status(404).json({ error: "Job not found" });
        return;
      }

      const { action } = req.body as z.infer<typeof swipeSchema>;
      const userId = req.authUser!.userId;

      const swipe = await UserSwipeModel.findOneAndUpdate(
        { userId, jobId: job._id },
        { $set: { action, swipedAt: new Date() } },
        { upsert: true, new: true }
      );

      res.json({
        status: "ok",
        jobId: String(job._id),
        action: swipe.action,
        swipedAt: swipe.swipedAt
      });
    } catch (err) {
      next(err);
    }
  }
);

export default router;
