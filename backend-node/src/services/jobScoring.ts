import {
  foldLabel,
  isPastDeadline,
  normalizeWorkplaceType,
  parseCompensationRange
} from "../utils/jobNormalizer.js";

/**
 * CV-to-JD matching & weighted scoring rubric.
 * Combines career-ops-hq/career-ops eligibility/compensation checks (MIT)
 * and ai-job-search-dev/ai-job-search 04-job-evaluation.md weights & fit bands (MIT).
 */

export interface ScoreableUser {
  role?: string;
  field?: string;
  stage?: string;
  location?: string;
  workType?: string;
  openCities?: string[];
  targetRoles?: string[];
  openToRelocate?: string;
  skills?: string[];
}

export interface ScoreableJob {
  title?: string;
  company?: string;
  location?: string;
  workType?: string;
  roles?: string[];
  skills?: string[];
  salaryText?: string;
  description?: string;
  postedAt?: Date | string;
  isActive?: boolean;
  deadline?: string;
}

export type FitBand = "Strong Fit" | "Good Fit" | "Moderate Fit" | "Weak Fit" | "Poor Fit";

export interface JobScoreResult {
  score: number;
  fitBand: FitBand;
  eligible: boolean;
  gateReasons: string[];
  matchedSkills: string[];
  missingSkills: string[];
  matchPitch: string;
  breakdown: {
    technical: number; // weight 0.30
    experience: number; // weight 0.25
    logistics: number; // weight 0.30
    careerSignal: number; // weight 0.15
  };
}

const CITIZENSHIP_OR_CLEARANCE_RE =
  /\b(?:must\s+be\s+a\s+(?:u\.?s\.?\s+)?citizen|permanent\s+resident\s+required|security\s+clearance\s+required|secret\s+clearance|active\s+clearance)\b/i;

function computeFitBand(score: number): FitBand {
  if (score >= 75) return "Strong Fit";
  if (score >= 60) return "Good Fit";
  if (score >= 45) return "Moderate Fit";
  if (score >= 30) return "Weak Fit";
  return "Poor Fit";
}

function evaluateTechnicalScore(
  userSkills: string[],
  jobSkills: string[],
  jobTitleAndDesc: string
): { score: number; matched: string[]; missing: string[] } {
  const userSet = new Set(userSkills.map((s) => foldLabel(s)).filter(Boolean));
  if (userSet.size === 0) {
    return { score: 50, matched: [], missing: jobSkills.slice(0, 5) };
  }

  const targetSkills =
    jobSkills.length > 0
      ? jobSkills
      : userSkills.filter((skill) =>
          jobTitleAndDesc.toLowerCase().includes(skill.toLowerCase())
        );

  if (targetSkills.length === 0) {
    return { score: 32, matched: [], missing: [] };
  }

  const matched: string[] = [];
  const missing: string[] = [];
  for (const reqSkill of targetSkills) {
    const folded = foldLabel(reqSkill);
    if (
      userSet.has(folded) ||
      [...userSet].some((u) => u.includes(folded) || folded.includes(u))
    ) {
      matched.push(reqSkill);
    } else {
      missing.push(reqSkill);
    }
  }

  const ratio = matched.length / Math.max(targetSkills.length, Math.min(userSet.size, 4));
  const score = Math.round(20 + ratio * 80);
  return { score: Math.min(100, score), matched, missing };
}

function evaluateExperienceScore(user: ScoreableUser, job: ScoreableJob): number {
  const titleFold = foldLabel(job.title ?? "");
  const stageFold = foldLabel(user.stage ?? "");

  const isSeniorPosting = /\b(staff|principal|director|vp|lead|senior|iii|iv)\b/.test(titleFold);
  const isEntryPosting = /\b(intern|internship|fresher|junior|graduate|new grad|associate|entry)\b/.test(
    titleFold
  );

  if (stageFold.includes("fresher") || stageFold.includes("0 1")) {
    if (isEntryPosting) return 92;
    if (isSeniorPosting) return 28;
    return 68;
  }

  if (stageFold.includes("1 2")) {
    if (isSeniorPosting) return 45;
    if (isEntryPosting) return 80;
    return 85;
  }

  return 72;
}

function evaluateLogisticsAndRoles(
  user: ScoreableUser,
  job: ScoreableJob
): { score: number; eligible: boolean; gateReasons: string[] } {
  const gateReasons: string[] = [];
  const text = `${job.title ?? ""}\n${job.description ?? ""}`;

  // Citizenship / clearance gate (04-job-evaluation.md)
  if (CITIZENSHIP_OR_CLEARANCE_RE.test(text) && user.location && !/usa|united states/i.test(user.location)) {
    gateReasons.push("Requires local citizenship or security clearance");
  }

  // Work-type filter
  const jobWorkType = job.workType ?? "Full time";
  const userWorkType = user.workType || "Both";
  if (userWorkType !== "Both" && userWorkType !== jobWorkType) {
    gateReasons.push(`Looking for ${userWorkType}, posting is ${jobWorkType}`);
  }

  // Location / remote gate
  const openCities = (user.openCities ?? []).map((c) => foldLabel(c));
  const jobLocFold = foldLabel(job.location ?? "");
  const isRemote = normalizeWorkplaceType(job.location ?? "") === "remote";
  const acceptsAny = openCities.length === 0 || openCities.includes("any");
  const cityMatched =
    acceptsAny ||
    (isRemote && openCities.includes("remote")) ||
    openCities.some((city) => city && jobLocFold.includes(city));

  if (!cityMatched && user.openToRelocate === "No") {
    gateReasons.push(`Location (${job.location ?? "Unknown"}) outside preferred cities`);
  }

  // Role alignment
  const userRoles = (user.targetRoles ?? []).map((r) => foldLabel(r));
  const jobRoles = (job.roles ?? []).map((r) => foldLabel(r));
  const titleFold = foldLabel(job.title ?? "");
  const roleMatches =
    userRoles.length === 0 ||
    userRoles.some(
      (ur) =>
        jobRoles.some((jr) => jr.includes(ur) || ur.includes(jr)) ||
        ur.split(" ").some((kw) => kw.length > 3 && titleFold.includes(kw))
    );

  if (userRoles.length > 0 && !roleMatches) {
    gateReasons.push(`Role (${jobRoles[0] ?? "Other"}) outside target roles`);
  }

  // Basic pay floor sanity check
  let payBonus = 10;
  if (job.salaryText) {
    const parsedPay = parseCompensationRange(job.salaryText);
    if (parsedPay.max && parsedPay.max > 0) payBonus = 15;
  }

  const baseLogistics = (cityMatched ? 48 : 15) + (roleMatches ? 38 : 0) + payBonus;
  const eligible = gateReasons.length === 0;
  return {
    score: Math.min(100, baseLogistics),
    eligible,
    gateReasons
  };
}

export function scoreJobForUser(
  user: ScoreableUser,
  job: ScoreableJob,
  now: Date = new Date()
): JobScoreResult {
  const gateReasons: string[] = [];

  if (job.isActive === false) {
    gateReasons.push("Posting is closed");
  }
  if (isPastDeadline(job.deadline, now)) {
    gateReasons.push("Application deadline has passed");
  }

  const descHaystack = `${job.title ?? ""}\n${job.description ?? ""}`;
  const tech = evaluateTechnicalScore(user.skills ?? [], job.skills ?? [], descHaystack);
  const experience = evaluateExperienceScore(user, job);
  const logistics = evaluateLogisticsAndRoles(user, job);
  gateReasons.push(...logistics.gateReasons);

  // Recency & verification signal (0-100)
  const ageDays = job.postedAt
    ? Math.max(0, (now.getTime() - new Date(job.postedAt).getTime()) / (1000 * 60 * 60 * 24))
    : 3;
  const careerSignal = Math.round(Math.max(35, 100 - ageDays * 3));

  const weighted = Math.round(
    tech.score * 0.3 +
      experience * 0.25 +
      logistics.score * 0.3 +
      careerSignal * 0.15
  );

  const eligible = gateReasons.length === 0;
  const finalScore = eligible ? Math.min(100, weighted) : Math.min(40, weighted);
  const fitBand = computeFitBand(finalScore);

  const matchedText =
    tech.matched.length > 0
      ? `Matches your ${tech.matched.slice(0, 3).join(", ")} background`
      : `Aligned with your ${user.field || user.role || "target"} goals`;

  const matchPitch = eligible
    ? `${matchedText} (${fitBand}, ${finalScore}% match).`
    : `${gateReasons[0]}.`;

  return {
    score: finalScore,
    fitBand,
    eligible,
    gateReasons,
    matchedSkills: tech.matched,
    missingSkills: tech.missing,
    matchPitch,
    breakdown: {
      technical: tech.score,
      experience,
      logistics: logistics.score,
      careerSignal
    }
  };
}
