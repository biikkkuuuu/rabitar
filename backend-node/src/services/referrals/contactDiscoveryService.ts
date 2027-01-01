import { env } from "../../config/env.js";
import { CompanyContactModel, type IDiscoveredContact } from "../../models/index.js";
import { resolveCompanyDomain } from "./domainResolver.js";
import { assessEmailConfidence, verifyDomainMx } from "./emailVerifier.js";

export interface ContactDiscoveryResult {
  companyName: string;
  companyDomain: string;
  mxValid: boolean;
  emailPattern: string;
  cacheHit: boolean;
  contacts: IDiscoveredContact[];
  warning?: string;
}

interface ApolloPerson {
  name?: string;
  first_name?: string;
  last_name?: string;
  title?: string;
  email?: string;
  email_status?: string;
  linkedin_url?: string;
}

interface HunterEmailEntry {
  value?: string;
  first_name?: string;
  last_name?: string;
  position?: string;
  linkedin?: string;
  confidence?: number;
  verification?: { status?: string };
}

function classifyPersona(title: string): "Recruiter" | "Hiring Manager" | "Peer" {
  const lower = title.toLowerCase();
  if (/\b(recruit|talent|people|hr|sourcing)\b/.test(lower)) return "Recruiter";
  if (/\b(manager|director|head|vp|lead|cto|engineering lead)\b/.test(lower)) {
    return "Hiring Manager";
  }
  return "Peer";
}

function buildPatternEmail(
  firstName: string,
  lastName: string,
  domain: string,
  pattern?: string
): string {
  const f = firstName.toLowerCase().replace(/[^a-z0-9]/g, "");
  const l = lastName.toLowerCase().replace(/[^a-z0-9]/g, "");
  if (!f) return `careers@${domain}`;
  if (!l) return `${f}@${domain}`;
  if (pattern?.includes("{f}{last}")) return `${f[0]}${l}@${domain}`;
  if (pattern?.includes("{first}_{last}")) return `${f}_${l}@${domain}`;
  return `${f}.${l}@${domain}`;
}

async function queryApolloContacts(
  domain: string,
  mxValid: boolean
): Promise<IDiscoveredContact[]> {
  if (!env.APOLLO_API_KEY.trim()) return [];
  try {
    const res = await fetch("https://api.apollo.io/api/v1/mixed_people/search", {
      method: "POST",
      signal: AbortSignal.timeout(8_000),
      headers: {
        "Content-Type": "application/json",
        "X-Api-Key": env.APOLLO_API_KEY.trim()
      },
      body: JSON.stringify({
        q_organization_domains: domain,
        person_titles: [
          "Technical Recruiter",
          "Talent Acquisition",
          "Engineering Manager",
          "Senior Software Engineer"
        ],
        per_page: 8
      })
    });
    if (!res.ok) return [];
    const data = (await res.json()) as { people?: ApolloPerson[] };
    const people = Array.isArray(data?.people) ? data.people : [];
    return people
      .filter((p) => (p.name || p.first_name) && (p.email || p.linkedin_url))
      .slice(0, 8)
      .map((p) => {
        const name = p.name?.trim() || `${p.first_name ?? ""} ${p.last_name ?? ""}`.trim();
        const title = p.title?.trim() || "Team Member";
        const email = p.email?.trim().toLowerCase() || "";
        const verified = p.email_status === "verified" && Boolean(email);
        const assessed = assessEmailConfidence({
          apiVerified: verified,
          mxValid,
          isFallbackPattern: !email
        });
        return {
          name,
          title,
          email: email || buildPatternEmail(p.first_name ?? name, p.last_name ?? "", domain),
          linkedinUrl: p.linkedin_url?.trim() || "",
          persona: classifyPersona(title),
          source: "apollo" as const,
          verificationStatus: assessed.verificationStatus,
          confidence: assessed.confidence
        };
      });
  } catch {
    return [];
  }
}

async function queryHunterContacts(
  domain: string,
  mxValid: boolean
): Promise<{ contacts: IDiscoveredContact[]; pattern: string }> {
  if (!env.HUNTER_API_KEY.trim()) return { contacts: [], pattern: "" };
  try {
    const url = `https://api.hunter.io/v2/domain-search?domain=${encodeURIComponent(
      domain
    )}&limit=8&api_key=${encodeURIComponent(env.HUNTER_API_KEY.trim())}`;
    const res = await fetch(url, { method: "GET", signal: AbortSignal.timeout(8_000) });
    if (!res.ok) return { contacts: [], pattern: "" };
    const json = (await res.json()) as {
      data?: { pattern?: string; emails?: HunterEmailEntry[] };
    };
    const pattern = json.data?.pattern ?? "";
    const emails = Array.isArray(json.data?.emails) ? json.data!.emails : [];
    const contacts = emails
      .filter((e) => e.value)
      .slice(0, 8)
      .map((e) => {
        const name = `${e.first_name ?? ""} ${e.last_name ?? ""}`.trim() || "Team Contact";
        const title = e.position?.trim() || "Team Member";
        const verified = e.verification?.status === "valid" || (e.confidence ?? 0) >= 85;
        const assessed = assessEmailConfidence({
          apiVerified: verified,
          mxValid,
          isFallbackPattern: false
        });
        return {
          name,
          title,
          email: e.value!.trim().toLowerCase(),
          linkedinUrl: e.linkedin?.trim() || "",
          persona: classifyPersona(title),
          source: "hunter" as const,
          verificationStatus: assessed.verificationStatus,
          confidence: assessed.confidence
        };
      });
    return { contacts, pattern };
  } catch {
    return { contacts: [], pattern: "" };
  }
}

function rankRealContacts(contacts: IDiscoveredContact[]): IDiscoveredContact[] {
  const confScore = (c: IDiscoveredContact["confidence"]) =>
    c === "High" ? 3 : c === "Medium" ? 2 : 1;
  const dedup = new Map<string, IDiscoveredContact>();
  for (const contact of contacts) {
    const key = contact.email || `${contact.name}:${contact.linkedinUrl}`;
    const existing = dedup.get(key);
    if (!existing || confScore(contact.confidence) > confScore(existing.confidence)) {
      dedup.set(key, contact);
    }
  }
  return [...dedup.values()].sort((a, b) => {
    const diff = confScore(b.confidence) - confScore(a.confidence);
    if (diff !== 0) return diff;
    return Number(Boolean(b.linkedinUrl)) - Number(Boolean(a.linkedinUrl));
  });
}

function buildFallbackPersonaContacts(
  companyName: string,
  domain: string,
  mxValid: boolean,
  pattern: string
): IDiscoveredContact[] {
  const emailPattern = pattern || "{first}.{last}";
  const assessment = assessEmailConfidence({
    apiVerified: false,
    mxValid,
    isFallbackPattern: true
  });

  const slugSearch = encodeURIComponent(companyName);
  return [
    {
      name: `${companyName} Talent Team`,
      title: "Technical Recruiter",
      email: buildPatternEmail("talent", "", domain, emailPattern),
      linkedinUrl: `https://www.linkedin.com/search/results/people/?keywords=Recruiter%20${slugSearch}`,
      persona: "Recruiter",
      source: "pattern_fallback",
      verificationStatus: assessment.verificationStatus,
      confidence: assessment.confidence
    },
    {
      name: `${companyName} Engineering Lead`,
      title: "Hiring Manager",
      email: buildPatternEmail("hiring", "team", domain, emailPattern),
      linkedinUrl: `https://www.linkedin.com/search/results/people/?keywords=Engineering%20Manager%20${slugSearch}`,
      persona: "Hiring Manager",
      source: "pattern_fallback",
      verificationStatus: assessment.verificationStatus,
      confidence: assessment.confidence
    },
    {
      name: `${companyName} Engineering Peer`,
      title: "Software Engineer",
      email: buildPatternEmail("engineering", "", domain, emailPattern),
      linkedinUrl: `https://www.linkedin.com/search/results/people/?keywords=Software%20Engineer%20${slugSearch}`,
      persona: "Peer",
      source: "pattern_fallback",
      verificationStatus: assessment.verificationStatus,
      confidence: assessment.confidence
    }
  ];
}

export async function discoverCompanyContacts(
  companyName: string
): Promise<ContactDiscoveryResult> {
  const companyDomain = await resolveCompanyDomain(companyName);

  // 1. Check MongoDB 30-day TTL cache first (ignore stale pattern fallback in production)
  const cached = await CompanyContactModel.findOne({ companyDomain }).lean();
  if (cached && cached.contacts.length > 0) {
    const validContacts = env.isProduction
      ? cached.contacts.filter((c) => c.source !== "pattern_fallback")
      : cached.contacts;

    if (validContacts.length > 0) {
      const onlyFallback = validContacts.every((c) => c.source === "pattern_fallback");
      return {
        companyName: cached.companyName,
        companyDomain: cached.companyDomain,
        mxValid: cached.mxValid,
        emailPattern: cached.emailPattern,
        cacheHit: true,
        contacts: validContacts,
        ...(onlyFallback
          ? {
              warning:
                "Dev-only domain pattern contacts. Add APOLLO_API_KEY or HUNTER_API_KEY for verified contacts."
            }
          : {})
      };
    }
  }

  // 2. Cache miss -> DNS MX check + Apollo/Hunter real contact enrichment
  const mx = await verifyDomainMx(companyDomain);
  const [apolloContacts, hunterRes] = await Promise.all([
    queryApolloContacts(companyDomain, mx.mxValid),
    queryHunterContacts(companyDomain, mx.mxValid)
  ]);

  const realContacts = rankRealContacts([...apolloContacts, ...hunterRes.contacts]);
  const emailPattern = hunterRes.pattern || "{first}.{last}";

  // 3. In production, NEVER fabricate pattern_fallback contacts
  if (realContacts.length === 0 && env.isProduction) {
    return {
      companyName,
      companyDomain,
      mxValid: mx.mxValid,
      emailPattern,
      cacheHit: false,
      contacts: [],
      warning: `No verified recruiter or employee contact found for ${companyName} (${companyDomain}). Configure APOLLO_API_KEY / HUNTER_API_KEY or reach out on LinkedIn directly.`
    };
  }

  const contacts =
    realContacts.length > 0
      ? realContacts
      : buildFallbackPersonaContacts(companyName, companyDomain, mx.mxValid, emailPattern);

  const warning =
    realContacts.length === 0
      ? "Dev-only domain pattern contacts (unverified). Add APOLLO_API_KEY or HUNTER_API_KEY for real verified contacts."
      : undefined;

  // 4. Persist discovered contacts in 30-day TTL cache
  await CompanyContactModel.findOneAndUpdate(
    { companyDomain },
    {
      $set: {
        companyDomain,
        companyName,
        mxValid: mx.mxValid,
        emailPattern,
        contacts,
        fetchedAt: new Date()
      }
    },
    { upsert: true, new: true }
  );

  return {
    companyName,
    companyDomain,
    mxValid: mx.mxValid,
    emailPattern,
    cacheHit: false,
    contacts,
    warning
  };
}
