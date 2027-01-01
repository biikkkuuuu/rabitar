import { AtsSourceModel } from "../models/index.js";

export interface CuratedAtsSeed {
  companyName: string;
  companySlug: string;
  provider: "greenhouse" | "lever" | "ashby";
  boardUrl: string;
  regionHint: "India" | "Global";
}

/**
 * Curated high-signal India + Global tech employer ATS boards.
 * Slugs verified from career-ops-hq/career-ops employer registry (MIT / CC BY 4.0).
 */
export const CURATED_ATS_SEEDS: readonly CuratedAtsSeed[] = [
  // India & India-hiring engineering orgs
  {
    companyName: "Razorpay",
    companySlug: "razorpaysoftwareprivatelimited",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/razorpaysoftwareprivatelimited",
    regionHint: "India"
  },
  {
    companyName: "Groww",
    companySlug: "groww",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/groww",
    regionHint: "India"
  },
  {
    companyName: "CRED",
    companySlug: "cred",
    provider: "lever",
    boardUrl: "https://jobs.lever.co/cred",
    regionHint: "India"
  },
  {
    companyName: "Meesho",
    companySlug: "meesho",
    provider: "lever",
    boardUrl: "https://jobs.lever.co/meesho",
    regionHint: "India"
  },
  {
    companyName: "Stripe",
    companySlug: "stripe",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/stripe",
    regionHint: "Global"
  },
  {
    companyName: "GitLab",
    companySlug: "gitlab",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/gitlab",
    regionHint: "Global"
  },
  {
    companyName: "Cloudflare",
    companySlug: "cloudflare",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/cloudflare",
    regionHint: "Global"
  },
  {
    companyName: "Databricks",
    companySlug: "databricks",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/databricks",
    regionHint: "Global"
  },
  {
    companyName: "Figma",
    companySlug: "figma",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/figma",
    regionHint: "Global"
  },
  {
    companyName: "Airbnb",
    companySlug: "airbnb",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/airbnb",
    regionHint: "Global"
  },
  {
    companyName: "Coinbase",
    companySlug: "coinbase",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/coinbase",
    regionHint: "Global"
  },
  {
    companyName: "Discord",
    companySlug: "discord",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/discord",
    regionHint: "Global"
  },
  {
    companyName: "Reddit",
    companySlug: "reddit",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/reddit",
    regionHint: "Global"
  },
  {
    companyName: "Pinterest",
    companySlug: "pinterest",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/pinterest",
    regionHint: "Global"
  },
  {
    companyName: "Robinhood",
    companySlug: "robinhood",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/robinhood",
    regionHint: "Global"
  },
  {
    companyName: "Vercel",
    companySlug: "vercel",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/vercel",
    regionHint: "Global"
  },
  {
    companyName: "Anthropic",
    companySlug: "anthropic",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/anthropic",
    regionHint: "Global"
  },
  {
    companyName: "Scale AI",
    companySlug: "scaleai",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/scaleai",
    regionHint: "Global"
  },
  {
    companyName: "Ramp",
    companySlug: "ramp",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/ramp",
    regionHint: "Global"
  },
  {
    companyName: "Brex",
    companySlug: "brex",
    provider: "greenhouse",
    boardUrl: "https://job-boards.greenhouse.io/brex",
    regionHint: "Global"
  },
  {
    companyName: "Linear",
    companySlug: "Linear",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/Linear",
    regionHint: "Global"
  },
  {
    companyName: "Notion",
    companySlug: "notion",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/notion",
    regionHint: "Global"
  },
  {
    companyName: "OpenAI",
    companySlug: "openai",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/openai",
    regionHint: "Global"
  },
  {
    companyName: "Perplexity",
    companySlug: "perplexity",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/perplexity",
    regionHint: "Global"
  },
  {
    companyName: "Supabase",
    companySlug: "supabase",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/supabase",
    regionHint: "Global"
  },
  {
    companyName: "PostHog",
    companySlug: "posthog",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/posthog",
    regionHint: "Global"
  },
  {
    companyName: "Plaid",
    companySlug: "plaid",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/plaid",
    regionHint: "Global"
  },
  {
    companyName: "Cohere",
    companySlug: "cohere",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/cohere",
    regionHint: "Global"
  },
  {
    companyName: "Cursor",
    companySlug: "cursor",
    provider: "ashby",
    boardUrl: "https://jobs.ashbyhq.com/cursor",
    regionHint: "Global"
  }
];

export async function upsertCuratedAtsSources(): Promise<number> {
  const ops = CURATED_ATS_SEEDS.map((seed) => ({
    updateOne: {
      filter: {
        provider: seed.provider,
        companySlug: seed.companySlug.toLowerCase()
      },
      update: {
        $setOnInsert: {
          companyName: seed.companyName,
          companySlug: seed.companySlug.toLowerCase(),
          provider: seed.provider,
          boardUrl: seed.boardUrl,
          isActive: true,
          lastJobCount: 0,
          errorCount: 0
        }
      },
      upsert: true
    }
  }));

  if (ops.length === 0) return 0;
  const result = await AtsSourceModel.bulkWrite(ops, { ordered: false });
  return result.upsertedCount;
}
