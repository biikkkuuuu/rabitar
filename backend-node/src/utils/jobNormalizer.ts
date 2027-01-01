import crypto from "node:crypto";

/**
 * Job field normalizers & deadline/deduplication utilities.
 * Adapted from career-ops-hq/career-ops (MIT) salary/workplace/country helpers
 * and ai-job-search-dev/ai-job-search (MIT) rank_state deadline & key rules.
 */

export type CompensationPeriod = "annual" | "monthly" | "weekly" | "daily" | "hourly";
export type NormalizedWorkplace = "remote" | "hybrid" | "onsite";
export type NormalizedEmployment = "internship" | "full_time" | "part_time" | "contract" | "temporary";

export interface ParsedCompensation {
  min?: number;
  max?: number;
  currency?: string;
  period?: CompensationPeriod;
}

const LEGAL_FORMS = new Set([
  "ab", "ag", "aps", "as", "asa", "bv", "co", "corp", "corporation", "gmbh",
  "group", "holding", "holdings", "inc", "incorporated", "kg", "limited",
  "llc", "llp", "ltd", "nv", "oy", "oyj", "plc", "pte", "pty", "pvt", "sa",
  "sarl", "sas", "se", "spa", "srl", "software"
]);

const INDIA_HINTS = [
  "india", "bangalore", "bengaluru", "mumbai", "delhi", "ncr", "hyderabad",
  "pune", "chennai", "kolkata", "gurgaon", "gurugram", "noida", "ind",
  "ahmedabad", "jaipur", "bhopal", "indore", "kochi", "chandigarh",
  "trivandrum", "thiruvananthapuram", "coimbatore", "nagpur", "lucknow",
  "surat", "vadodara"
];

const WORKPLACE_ALIASES: Record<NormalizedWorkplace, Set<string>> = {
  remote: new Set(["remote", "teletravail", "homeoffice", "home office", "remoto", "100 remoto", "wfh", "anywhere"]),
  hybrid: new Set(["hybrid", "hybride", "hibrido", "hybrydowo", "flexible"]),
  onsite: new Set(["onsite", "on site", "on-site", "in office", "in-office", "vor ort", "presencial", "presentiel"])
};

const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

export function foldLabel(value: string): string {
  return value
    .toLowerCase()
    .normalize("NFKD")
    .replace(/\p{M}/gu, "")
    .replace(/ß/g, "ss")
    .replace(/ł/g, "l")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

export function unifyRangeDashes(raw: string): string {
  return raw.replace(/[\u2010-\u2012\u2212\uFE63\uFF0D–—]/g, "-");
}

/**
 * Handles US/UK grouping ("123,684.50"), EU grouping ("45.000,00"),
 * and Indian 3-2-2 grouping ("12,00,000").
 */
export function canonicalizeSeparators(numStr: string): string {
  const lastComma = numStr.lastIndexOf(",");
  const lastDot = numStr.lastIndexOf(".");

  if (lastComma !== -1 && lastDot !== -1) {
    const decimal = lastComma > lastDot ? "," : ".";
    const grouping = decimal === "," ? "." : ",";
    return numStr.split(grouping).join("").replace(decimal, ".");
  }

  const sep = lastComma !== -1 ? "," : lastDot !== -1 ? "." : null;
  if (!sep) return numStr;

  // Indian numbering system (e.g., 12,00,000 or 1,50,000)
  if (sep === "," && /^\d{1,2}(?:,\d{2})+,\d{3}$/.test(numStr)) {
    return numStr.replace(/,/g, "");
  }

  const grouped = new RegExp(`(\\d)\\${sep}(?=\\d{3}(?!\\d))`, "g");
  return numStr.replace(grouped, "$1").replace(sep, ".");
}

export function detectCompensationPeriod(raw: string): CompensationPeriod | undefined {
  const s = raw.toLowerCase();
  if (/(\/\s*(?:yr|year|y|annum)|\b(?:per\s+year|annually|yearly|p\.?a\.?|lpa)\b)/.test(s)) {
    return "annual";
  }
  if (/(\/\s*(?:mo|month)|\b(?:per\s+month|monthly|pcm|\/m)\b)/.test(s)) {
    return "monthly";
  }
  if (/(\/\s*(?:wk|week)|\b(?:per\s+week|weekly)\b)/.test(s)) {
    return "weekly";
  }
  if (/(\/\s*(?:day|d)|\b(?:per\s+day|daily)\b)/.test(s)) {
    return "daily";
  }
  if (/(\/\s*(?:hr|hour|h)|\b(?:per\s+hour|hourly)\b)/.test(s)) {
    return "hourly";
  }
  return undefined;
}

export function detectCurrency(raw: string): string | undefined {
  const s = raw.trim();
  if (/₹|\binr\b|\blpa\b|\blakhs?\b/i.test(s)) return "INR";
  if (/€|\beur\b/i.test(s)) return "EUR";
  if (/£|\bgbp\b/i.test(s)) return "GBP";
  if (/\$|\busd\b/i.test(s)) return "USD";
  return undefined;
}

export function parseCompensationRange(raw: string): ParsedCompensation {
  const clean = unifyRangeDashes(raw).trim();
  if (!clean) return {};

  const currency = detectCurrency(clean);
  let period = detectCompensationPeriod(clean);
  const isLpa = /\blpa\b|\blakhs?\b/i.test(clean);
  if (isLpa && !period) period = "annual";

  const matches = [...clean.matchAll(/(\d[\d.,]*)\s*([km])?/gi)]
    .map((m) => {
      const base = Number(canonicalizeSeparators(m[1]));
      if (!Number.isFinite(base)) return NaN;
      const suffix = (m[2] ?? "").toLowerCase();
      if (isLpa) return base * 100_000;
      if (suffix === "k") return base * 1_000;
      if (suffix === "m") return base * 1_000_000;
      return base;
    })
    .filter((n) => Number.isFinite(n) && n > 0);

  if (matches.length === 0) return { currency, period };
  const min = Math.min(...matches.slice(0, 2));
  const max = Math.max(...matches.slice(0, 2));
  return { min, max, currency, period };
}

export function normalizeWorkplaceType(raw?: unknown): NormalizedWorkplace | undefined {
  if (typeof raw !== "string") return undefined;
  const folded = foldLabel(raw);
  if (!folded) return undefined;
  for (const kind of ["remote", "hybrid", "onsite"] as const) {
    if (WORKPLACE_ALIASES[kind].has(folded) || folded.includes(kind)) {
      return kind;
    }
  }
  return undefined;
}

export function normalizeEmploymentType(raw?: unknown): NormalizedEmployment | undefined {
  if (typeof raw !== "string") return undefined;
  const folded = foldLabel(raw);
  if (!folded) return undefined;

  // Respect negations ("non-contract", "no interns")
  const hasNegatedContract = /\b(non|no|not)\s+contract/.test(folded);
  const hasNegatedIntern = /\b(non|no|not)\s+intern/.test(folded);

  if (!hasNegatedIntern && /\b(intern|internship|trainee|apprentice|stage)\b/.test(folded)) {
    return "internship";
  }
  if (!hasNegatedContract && /\b(contract|contractor|freelance)\b/.test(folded)) {
    return "contract";
  }
  if (/\b(part time|parttime)\b/.test(folded)) return "part_time";
  if (/\b(temporary|temp|seasonal)\b/.test(folded)) return "temporary";
  if (/\b(full time|fulltime|permanent|regular)\b/.test(folded)) return "full_time";
  return undefined;
}

export function toRabitarWorkType(
  rawEmployment?: string,
  title?: string
): "Internships" | "Full time" | "Both" {
  const norm = normalizeEmploymentType(rawEmployment) ?? normalizeEmploymentType(title);
  if (norm === "internship") return "Internships";
  return "Full time";
}

export function inferRegionFromLocation(location: string): "India" | "Global" {
  const folded = foldLabel(location);
  if (!folded) return "Global";
  return INDIA_HINTS.some((hint) => new RegExp(`\\b${hint}\\b`).test(folded))
    ? "India"
    : "Global";
}

export function normalizeCompanyKey(name: string): string {
  const words = name
    .toLowerCase()
    .replace(/[^a-z0-9+\s]/g, " ")
    .split(/\s+/)
    .filter(Boolean);
  while (words.length > 1 && LEGAL_FORMS.has(words[words.length - 1])) {
    words.pop();
  }
  return words.join("");
}

export function computeCanonicalJobKey(company: string, title: string, location: string): string {
  const normCompany = normalizeCompanyKey(company);
  const normTitle = foldLabel(title);
  const normLoc = normalizeWorkplaceType(location) === "remote" ? "remote" : foldLabel(location);
  return crypto
    .createHash("sha256")
    .update(`${normCompany}|${normTitle}|${normLoc}`)
    .digest("hex");
}

/**
 * Defensive ISO date parsing (Rule 6): anything other than strict YYYY-MM-DD returns null.
 */
export function parseIsoDateStrict(raw?: unknown): Date | null {
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim();
  if (!ISO_DATE_RE.test(trimmed)) return null;
  const parsed = new Date(`${trimmed}T00:00:00.000Z`);
  if (Number.isNaN(parsed.getTime())) return null;
  // Verify no calendar overflow (e.g., 2026-02-31)
  if (!parsed.toISOString().startsWith(trimmed)) return null;
  return parsed;
}

/**
 * Past-deadline check: missing or unparseable deadlines stay eligible;
 * only strict ISO dates strictly before today UTC are filtered out.
 */
export function isPastDeadline(deadline?: unknown, now: Date = new Date()): boolean {
  const parsed = parseIsoDateStrict(deadline);
  if (!parsed) return false;
  const todayUtc = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  return parsed.getTime() < todayUtc.getTime();
}
