import { Router } from "express";
import { Types } from "mongoose";
import { z } from "zod";
import { ApplicationModel, JobModel, UserModel, type IApplication } from "../models/index.js";
import { requireAuth, type AuthenticatedRequest } from "../middleware/auth.js";
import { validateBody } from "../middleware/validate.js";
import { generateAiResponse } from "../services/aiRouter.js";
import { loadUserResumePdfAttachment, sendGmailEmail } from "../services/gmailService.js";
import { scoreJobForUser } from "../services/jobScoring.js";
import {
  buildApplicationReviewerPrompt,
  buildOutreachDrafterPrompt,
  generateDeterministicFallbackOutreach,
  type OutreachPersona
} from "../services/outreachPrompts.js";

const router = Router();

const VALID_STAGES = ["Filling", "Ready", "Applied", "Interview", "Offer", "Rejected"] as const;

const createApplicationSchema = z.object({
  jobId: z.string().trim().min(1, "jobId is required"),
  persona: z.enum(["Recruiter", "Hiring Manager", "Peer"]).optional().default("Recruiter"),
  sentVia: z.enum(["gmail", "external_form", "manual"]).optional().default("gmail")
});

const patchApplicationSchema = z
  .object({
    stage: z.enum(VALID_STAGES).optional(),
    emailSubject: z.string().trim().max(240).optional(),
    emailDraft: z.string().trim().max(5000).optional(),
    recipientEmail: z.union([z.string().trim().email().max(160), z.literal("")]).optional(),
    sentVia: z.enum(["gmail", "external_form", "manual"]).optional()
  })
  .refine(
    (val) =>
      val.stage !== undefined ||
      val.emailSubject !== undefined ||
      val.emailDraft !== undefined ||
      val.recipientEmail !== undefined ||
      val.sentVia !== undefined,
    { message: "At least one field must be updated" }
  );

function parseJsonObject(raw: string): Record<string, unknown> | null {
  try {
    const cleaned = raw.replace(/^```json\s*/i, "").replace(/```$/i, "").trim();
    const parsed = JSON.parse(cleaned);
    return parsed && typeof parsed === "object" ? (parsed as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

async function generateTailoredApplicationNote(
  user: Parameters<typeof buildOutreachDrafterPrompt>[0],
  job: Parameters<typeof buildOutreachDrafterPrompt>[1],
  persona: OutreachPersona
): Promise<{ subject: string; emailDraft: string; modelUsed: string }> {
  const defaultSubject = `Application for ${job.title || "Role"} — ${user.name || "Candidate"}`;
  const drafterBundle = buildOutreachDrafterPrompt(user, job, persona);

  const drafterRes = await generateAiResponse({
    task: "draft",
    systemInstruction: drafterBundle.systemInstruction,
    prompt: drafterBundle.userPrompt,
    temperature: 0.35,
    maxTokens: 450,
    jsonMode: true,
    validateJson: (obj) =>
      Boolean(obj && typeof obj === "object" && typeof (obj as Record<string, unknown>).emailBody === "string")
  });

  if (drafterRes) {
    const parsedDraft = parseJsonObject(drafterRes.text);
    const subject =
      typeof parsedDraft?.subject === "string" && parsedDraft.subject.trim()
        ? parsedDraft.subject.trim()
        : defaultSubject;
    let body =
      typeof parsedDraft?.emailBody === "string" && parsedDraft.emailBody.trim()
        ? parsedDraft.emailBody.trim()
        : "";

    if (body) {
      // Second-pass reviewer check to enforce grounding and remove AI slop
      const reviewer = buildApplicationReviewerPrompt(
        user,
        body,
        job.title || "Role",
        job.company || "Company"
      );
      const reviewRes = await generateAiResponse({
        task: "draft",
        systemInstruction: reviewer.systemInstruction,
        prompt: reviewer.userPrompt,
        temperature: 0.2,
        maxTokens: 450,
        jsonMode: true
      });
      const parsedReview = reviewRes ? parseJsonObject(reviewRes.text) : null;
      if (typeof parsedReview?.revisedText === "string" && parsedReview.revisedText.trim()) {
        body = parsedReview.revisedText.trim();
      }
      return {
        subject,
        emailDraft: body,
        modelUsed: `${drafterRes.providerUsed}-drafter-reviewer`
      };
    }
  }

  const fallback = generateDeterministicFallbackOutreach(user, job);
  return {
    subject: defaultSubject,
    emailDraft: fallback[persona],
    modelUsed: "deterministic-fallback"
  };
}

function serializeApplication(
  app: IApplication,
  populatedJob?: {
    _id?: unknown;
    title?: string;
    company?: string;
    location?: string;
    region?: string;
    workType?: string;
    sourceUrl?: string;
    skills?: string[];
  },
  matchScore = 78
) {
  const jobTitle = populatedJob?.title || app.role;
  const company = populatedJob?.company || app.company;
  const locations = populatedJob?.location ? [populatedJob.location] : [];

  return {
    id: String(app._id),
    jobId: String(populatedJob?._id ?? app.jobId),
    jobTitle,
    title: jobTitle,
    company,
    locations,
    location: populatedJob?.location || "",
    sourceUrl: populatedJob?.sourceUrl || "",
    matchScore,
    stage: app.stage,
    date: (app.appliedAt ?? app.updatedAt).toISOString().slice(0, 10),
    filledCount: app.stage === "Filling" ? 3 : 7,
    totalQuestions: 7,
    cvVersionTag: app.tailoredCvUrl ? "v1.0 · Tailored" : "v1.0 · Master",
    tailoredCvUrl: app.tailoredCvUrl,
    emailSubject: app.emailSubject,
    emailDraft: app.emailDraft,
    sentVia: app.sentVia,
    appliedAt: app.appliedAt?.toISOString() ?? null,
    updatedAt: app.updatedAt.toISOString()
  };
}

router.post(
  "/",
  requireAuth,
  validateBody(createApplicationSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const { jobId, persona, sentVia } = req.body as z.infer<typeof createApplicationSchema>;
      if (!Types.ObjectId.isValid(jobId)) {
        res.status(400).json({ error: "Invalid jobId" });
        return;
      }

      const userId = req.authUser!.userId;
      const [user, job] = await Promise.all([
        UserModel.findById(userId).lean(),
        JobModel.findById(jobId).lean()
      ]);

      if (!user) {
        res.status(404).json({ error: "User not found" });
        return;
      }
      if (!job) {
        res.status(404).json({ error: "Job not found" });
        return;
      }

      // Idempotent lookup: start/preserve progression (Filling -> Ready)
      const existing = await ApplicationModel.findOne({ userId, jobId: job._id });
      const { subject, emailDraft, modelUsed } = await generateTailoredApplicationNote(
        user,
        job,
        persona
      );

      const tailoredCvUrl = user.resumeUrl || "";
      const scoreResult = scoreJobForUser(user, job);

      let saved: IApplication;
      if (existing) {
        const nextStage =
          existing.stage === "Filling" ? "Ready" : existing.stage;
        existing.stage = nextStage;
        existing.tailoredCvUrl = tailoredCvUrl || existing.tailoredCvUrl;
        existing.emailSubject = subject;
        existing.emailDraft = emailDraft;
        existing.sentVia = sentVia;
        saved = await existing.save();
      } else {
        // Create initially as Filling, then transition cleanly to Ready once draft is built
        const created = await ApplicationModel.create({
          userId,
          jobId: job._id,
          company: job.company,
          role: job.title,
          stage: "Filling",
          tailoredCvUrl,
          emailSubject: subject,
          emailDraft,
          sentVia
        });
        created.stage = "Ready";
        saved = await created.save();
      }

      res.status(existing ? 200 : 201).json({
        ...serializeApplication(saved, job, scoreResult.score),
        modelUsed
      });
    } catch (err) {
      next(err);
    }
  }
);

router.get("/", requireAuth, async (req: AuthenticatedRequest, res, next) => {
  try {
    const userId = req.authUser!.userId;
    const stageQuery = typeof req.query.stage === "string" ? req.query.stage.trim() : "";

    const user = await UserModel.findById(userId).lean();
    if (!user) {
      res.status(404).json({ error: "User not found" });
      return;
    }

    const filter: Record<string, unknown> = { userId };
    if (stageQuery && VALID_STAGES.includes(stageQuery as (typeof VALID_STAGES)[number])) {
      filter.stage = stageQuery;
    }

    const apps = await ApplicationModel.find(filter)
      .populate("jobId", "title company location region workType sourceUrl skills salaryText description roles postedAt isActive")
      .sort({ updatedAt: -1 });

    const countsByStage: Record<string, number> = {
      Filling: 0,
      Ready: 0,
      Applied: 0,
      Interview: 0,
      Offer: 0,
      Rejected: 0
    };

    const items = apps.map((app) => {
      countsByStage[app.stage] = (countsByStage[app.stage] ?? 0) + 1;
      const populatedJob =
        app.jobId && typeof app.jobId === "object" && "title" in app.jobId
          ? (app.jobId as unknown as {
              _id: unknown;
              title: string;
              company: string;
              location: string;
              region: string;
              workType: string;
              sourceUrl: string;
              skills: string[];
              salaryText?: string;
              description?: string;
              roles?: string[];
              postedAt?: Date;
              isActive?: boolean;
            })
          : undefined;
      const scoreResult = populatedJob
        ? scoreJobForUser(user, populatedJob)
        : { score: 78 };
      return serializeApplication(app, populatedJob, scoreResult.score);
    });

    res.json({
      items,
      countsByStage,
      total: items.length
    });
  } catch (err) {
    next(err);
  }
});

router.patch(
  "/:id",
  requireAuth,
  validateBody(patchApplicationSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const rawId = req.params.id;
      const appId = Array.isArray(rawId) ? rawId[0] : rawId;
      if (!Types.ObjectId.isValid(appId)) {
        res.status(400).json({ error: "Invalid application id" });
        return;
      }

      const body = req.body as z.infer<typeof patchApplicationSchema>;
      const userId = req.authUser!.userId;

      const app = await ApplicationModel.findOne({ _id: appId, userId });
      if (!app) {
        res.status(404).json({ error: "Application not found" });
        return;
      }

      if (body.stage !== undefined) {
        app.stage = body.stage;
        if (body.stage === "Applied" && !app.appliedAt) {
          app.appliedAt = new Date();
        }
      }
      if (body.emailSubject !== undefined) app.emailSubject = body.emailSubject;
      if (body.emailDraft !== undefined) app.emailDraft = body.emailDraft;
      if (body.sentVia !== undefined) app.sentVia = body.sentVia;

      const updated = await app.save();
      const [user, job] = await Promise.all([
        UserModel.findById(userId).lean(),
        JobModel.findById(updated.jobId).lean()
      ]);

      let deliveryMode: "gmail_api" | "dry_run_draft" = "dry_run_draft";
      let gmailMessageId = "";
      let gmailDispatchReason: string | null = null;
      let hasAttachment = false;

      if (body.stage === "Applied" && updated.sentVia === "gmail" && user) {
        const attachment = await loadUserResumePdfAttachment(user);
        const gmailRes = await sendGmailEmail({
          user,
          to: body.recipientEmail || "",
          subject: updated.emailSubject || `Application for ${updated.role}`,
          body: updated.emailDraft,
          attachment
        });
        deliveryMode = gmailRes.mode;
        gmailMessageId = gmailRes.messageId ?? "";
        gmailDispatchReason = gmailRes.reason ?? null;
        hasAttachment = Boolean(gmailRes.hasAttachment);
      }

      const matchScore = user && job ? scoreJobForUser(user, job).score : 78;

      res.json({
        ...serializeApplication(updated, job ?? undefined, matchScore),
        deliveryMode,
        gmailMessageId,
        hasAttachment,
        gmailDispatchReason
      });
    } catch (err) {
      next(err);
    }
  }
);

export default router;
