import { AtsSourceModel, JobModel } from "../../models/index.js";
import {
  computeCanonicalJobKey,
  inferRegionFromLocation,
  isPastDeadline,
  normalizeWorkplaceType,
  toRabitarWorkType
} from "../../utils/jobNormalizer.js";
import { guardUntrustedJobPosting } from "../../utils/postingGuard.js";
import {
  fetchAshbyBoard,
  fetchGreenhouseBoard,
  fetchLeverBoard,
  fetchRemotiveJobs,
  type RawFetchedJob
} from "./atsFetchers.js";

const EXTRACTION_SKILLS = [
  "Kotlin", "Java", "Python", "TypeScript", "JavaScript", "Node.js", "Express",
  "React", "Next.js", "Jetpack Compose", "Android", "Swift", "iOS", "Flutter",
  "SQL", "PostgreSQL", "MongoDB", "Redis", "GraphQL", "REST API", "Docker",
  "Kubernetes", "AWS", "GCP", "Firebase", "Git", "CI/CD", "TensorFlow",
  "PyTorch", "Machine Learning", "Data Analysis", "Figma", "UI/UX", "Go", "Rust", "C++"
];

const ROLE_BUCKETS: Array<[string, RegExp]> = [
  ["Software Engineering", /\b(software|backend|frontend|full[\s-]?stack|mobile|android|ios|sde|platform|systems|infra|devops|cloud|engineer|developer)\b/i],
  ["Data Science & Analytics", /\b(data|analytics|ml|machine learning|ai|scientist|bi|etl)\b/i],
  ["Product Management", /\b(product manager|product owner|apm|product lead)\b/i],
  ["Design", /\b(design|ux|ui|product designer|figma)\b/i],
  ["Marketing & Growth", /\b(marketing|growth|seo|brand|content)\b/i],
  ["Sales & Business Development", /\b(sales|account executive|sdr|bdr|partnerships|business development)\b/i],
  ["Human Resources", /\b(recruiter|recruiting|talent|people ops|human resources|hr)\b/i],
  ["Legal", /\b(legal|counsel|compliance|risk|regulatory|policy)\b/i],
  ["Operations", /\b(operations|ops|supply chain|program manager)\b/i],
  ["Finance", /\b(finance|accounting|fp&a|audit|nbfc|credit)\b/i]
];

export interface IngestionStats {
  boardsPolled: number;
  fetchedCount: number;
  insertedCount: number;
  mergedCount: number;
  skippedCount: number;
  errors: string[];
}

function escapeRegExp(str: string): string {
  return str.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function extractSkills(text: string): string[] {
  return EXTRACTION_SKILLS.filter((skill) => {
    const re = new RegExp(`(^|[^a-z0-9+])${escapeRegExp(skill)}([^a-z0-9+]|$)`, "i");
    return re.test(text);
  });
}

function inferRoles(title: string, dept?: string): string[] {
  const haystack = `${title} ${dept ?? ""}`;
  const matched = ROLE_BUCKETS.filter(([, re]) => re.test(haystack)).map(([label]) => label);
  return matched.length > 0 ? matched : ["Other"];
}

function inferGlobalPerk(location: string, text: string, region: "India" | "Global"): string {
  const combined = `${location} ${text}`;
  if (/\b(visa sponsor|sponsorship|relocation)\b/i.test(combined)) return "Visa Sponsor";
  if (normalizeWorkplaceType(location) === "remote") return "Remote";
  return region === "Global" ? "Global" : "Direct ATS";
}

export async function normalizeAndUpsertJobs(
  rawJobs: RawFetchedJob[]
): Promise<{ inserted: number; merged: number; skipped: number }> {
  let inserted = 0;
  let merged = 0;
  let skipped = 0;
  const dedupCutoff = new Date(Date.now() - 14 * 24 * 60 * 60 * 1000);

  for (const raw of rawJobs) {
    if (isPastDeadline(raw.deadline)) {
      skipped++;
      continue;
    }

    const guarded = guardUntrustedJobPosting(raw.description, 8_000);
    const cleanDesc = guarded.cleanText || `${raw.title} at ${raw.company}`;
    const canonicalKey = computeCanonicalJobKey(raw.company, raw.title, raw.location);
    const region = inferRegionFromLocation(raw.location);
    const workType = toRabitarWorkType(raw.rawEmploymentType, raw.title);
    const skills = extractSkills(`${raw.title}\n${cleanDesc}`);
    const roles = inferRoles(raw.title, raw.rawDepartment);
    const globalPerk = inferGlobalPerk(raw.location, cleanDesc, region);
    const countryFormat = region === "India" ? "India" : "Global";

    const existing = await JobModel.findOne({
      $or: [
        { sourceUrl: raw.sourceUrl },
        { canonicalKey, updatedAt: { $gte: dedupCutoff } }
      ]
    });

    if (existing) {
      await JobModel.updateOne(
        { _id: existing._id },
        {
          $addToSet: { sources: raw.sourceTag },
          $set: {
            isActive: true,
            ...(existing.skills.length === 0 && skills.length > 0 ? { skills } : {}),
            ...(existing.salaryText === "" && raw.salaryText ? { salaryText: raw.salaryText } : {})
          }
        }
      );
      merged++;
      continue;
    }

    try {
      await JobModel.create({
        canonicalKey,
        title: raw.title,
        company: raw.company,
        companySlug: raw.companySlug.toLowerCase(),
        location: raw.location,
        region,
        workType,
        roles,
        skills,
        salaryText: raw.salaryText ?? "",
        description: cleanDesc,
        sources: [raw.sourceTag],
        sourceUrl: raw.sourceUrl,
        externalId: raw.externalId,
        countryFormat,
        globalPerk,
        postedAt: Number.isNaN(raw.postedAt.getTime()) ? new Date() : raw.postedAt,
        isActive: true
      });
      inserted++;
    } catch (err) {
      // Concurrent canonicalKey / sourceUrl race safety
      const code = (err as { code?: number })?.code;
      if (code === 11000) {
        await JobModel.updateOne(
          { $or: [{ sourceUrl: raw.sourceUrl }, { canonicalKey }] },
          { $addToSet: { sources: raw.sourceTag }, $set: { isActive: true } }
        );
        merged++;
      } else {
        skipped++;
      }
    }
  }

  return { inserted, merged, skipped };
}

export async function ingestAtsBoards(options: {
  limitBoards?: number;
  maxJobsPerBoard?: number;
} = {}): Promise<IngestionStats> {
  const limitBoards = Math.min(Math.max(options.limitBoards ?? 10, 1), 50);
  const maxJobsPerBoard = Math.min(Math.max(options.maxJobsPerBoard ?? 25, 1), 100);

  // Pick oldest-polled active boards first (staggered rotation)
  const boards = await AtsSourceModel.find({ isActive: true })
    .sort({ lastPolledAt: 1, createdAt: 1 })
    .limit(limitBoards);

  const stats: IngestionStats = {
    boardsPolled: 0,
    fetchedCount: 0,
    insertedCount: 0,
    mergedCount: 0,
    skippedCount: 0,
    errors: []
  };

  // Controlled concurrency (4 boards at a time)
  const concurrency = 4;
  for (let i = 0; i < boards.length; i += concurrency) {
    const chunk = boards.slice(i, i + concurrency);
    await Promise.all(
      chunk.map(async (board) => {
        stats.boardsPolled++;
        try {
          let rawJobs: RawFetchedJob[] = [];
          if (board.provider === "greenhouse") {
            rawJobs = await fetchGreenhouseBoard(board.companyName, board.companySlug, maxJobsPerBoard);
          } else if (board.provider === "lever") {
            rawJobs = await fetchLeverBoard(board.companyName, board.companySlug, maxJobsPerBoard);
          } else {
            rawJobs = await fetchAshbyBoard(board.companyName, board.companySlug, maxJobsPerBoard);
          }

          stats.fetchedCount += rawJobs.length;
          const res = await normalizeAndUpsertJobs(rawJobs);
          stats.insertedCount += res.inserted;
          stats.mergedCount += res.merged;
          stats.skippedCount += res.skipped;

          await AtsSourceModel.updateOne(
            { _id: board._id },
            {
              $set: {
                lastPolledAt: new Date(),
                lastJobCount: rawJobs.length,
                errorCount: 0
              }
            }
          );
        } catch (err) {
          const msg = `${board.provider}/${board.companySlug}: ${(err as Error).message}`;
          stats.errors.push(msg);
          await AtsSourceModel.updateOne(
            { _id: board._id },
            {
              $set: { lastPolledAt: new Date() },
              $inc: { errorCount: 1 }
            }
          );
        }
      })
    );
  }

  return stats;
}

export async function ingestRemotiveFeed(maxJobs = 40): Promise<IngestionStats> {
  const stats: IngestionStats = {
    boardsPolled: 1,
    fetchedCount: 0,
    insertedCount: 0,
    mergedCount: 0,
    skippedCount: 0,
    errors: []
  };

  try {
    const rawJobs = await fetchRemotiveJobs(maxJobs);
    stats.fetchedCount = rawJobs.length;
    const res = await normalizeAndUpsertJobs(rawJobs);
    stats.insertedCount = res.inserted;
    stats.mergedCount = res.merged;
    stats.skippedCount = res.skipped;
  } catch (err) {
    stats.errors.push(`remotive: ${(err as Error).message}`);
  }

  return stats;
}

export async function markStaleJobsInactive(staleDays = 30): Promise<number> {
  const cutoff = new Date(Date.now() - staleDays * 24 * 60 * 60 * 1000);
  const result = await JobModel.updateMany(
    {
      isActive: true,
      postedAt: { $lt: cutoff },
      updatedAt: { $lt: cutoff }
    },
    { $set: { isActive: false } }
  );
  return result.modifiedCount;
}
