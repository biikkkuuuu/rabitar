import { AtsSourceModel } from "../models/index.js";

export interface CuratedAtsSeed {
  companyName: string;
  companySlug: string;
  provider: "greenhouse" | "lever" | "ashby";
  boardUrl: string;
  regionHint: "India" | "Global";
}

function gh(companyName: string, companySlug: string, regionHint: "India" | "Global" = "Global"): CuratedAtsSeed {
  return {
    companyName,
    companySlug,
    provider: "greenhouse",
    boardUrl: `https://job-boards.greenhouse.io/${companySlug}`,
    regionHint
  };
}

function lv(companyName: string, companySlug: string, regionHint: "India" | "Global" = "Global"): CuratedAtsSeed {
  return {
    companyName,
    companySlug,
    provider: "lever",
    boardUrl: `https://jobs.lever.co/${companySlug}`,
    regionHint
  };
}

function ab(companyName: string, companySlug: string, regionHint: "India" | "Global" = "Global"): CuratedAtsSeed {
  return {
    companyName,
    companySlug,
    provider: "ashby",
    boardUrl: `https://jobs.ashbyhq.com/${companySlug}`,
    regionHint
  };
}

/**
 * 110+ active India + Global tech employer ATS boards across Greenhouse, Lever, and Ashby.
 * Includes India-first startups, India engineering hubs (Bangalore/NCR/Pune/Hyderabad),
 * and global remote-friendly engineering companies.
 */
export const CURATED_ATS_SEEDS: readonly CuratedAtsSeed[] = [
  // --- India & India-Engineering Hubs ---
  gh("Razorpay", "razorpaysoftwareprivatelimited", "India"),
  gh("Groww", "groww", "India"),
  gh("Postman", "postman", "India"),
  gh("BrowserStack", "browserstack", "India"),
  gh("Hasura", "hasura", "India"),
  gh("Rippling", "rippling", "India"),
  gh("Rubrik", "rubrik", "India"),
  gh("Harness", "harness", "India"),
  gh("Cohesity", "cohesity", "India"),
  gh("Nutanix", "nutanix", "India"),
  gh("Zscaler", "zscaler", "India"),
  gh("Freshworks", "freshworks", "India"),
  gh("Innovaccer", "innovaccer", "India"),
  gh("PhonePe", "phonepe", "India"),
  gh("Dream11", "dream11", "India"),
  gh("Gojek", "gojek", "India"),
  gh("Grab", "grab", "India"),
  gh("Druva", "druva", "India"),
  gh("Amagi", "amagi", "India"),
  gh("Whatfix", "whatfix", "India"),
  gh("CleverTap", "clevertap", "India"),
  gh("MoEngage", "moengage", "India"),
  gh("Chargebee", "chargebee", "India"),
  gh("Tekion", "tekion", "India"),
  gh("Hevo Data", "hevodata", "India"),
  lv("CRED", "cred", "India"),
  lv("Meesho", "meesho", "India"),
  lv("Atlassian", "atlassian", "India"),
  lv("HighLevel", "gohighlevel", "India"),
  lv("Plum", "plumhq", "India"),
  lv("Licious", "licious", "India"),
  lv("Smallcase", "smallcase", "India"),
  lv("Khatabook", "khatabook", "India"),
  lv("Paytm", "paytm", "India"),
  lv("Acko", "acko", "India"),
  lv("Zepto", "zeptonow", "India"),
  ab("Deel", "deel", "India"),
  ab("LambdaTest", "lambdatest", "India"),
  ab("Sprinto", "sprinto", "India"),
  ab("Sarvam AI", "sarvam", "India"),

  // --- Global Tech & Remote-Friendly Engineering Orgs (Many hire in India + Visa/Remote) ---
  gh("Stripe", "stripe", "Global"),
  gh("GitLab", "gitlab", "Global"),
  gh("Cloudflare", "cloudflare", "Global"),
  gh("Databricks", "databricks", "Global"),
  gh("Figma", "figma", "Global"),
  gh("Airbnb", "airbnb", "Global"),
  gh("Coinbase", "coinbase", "Global"),
  gh("Discord", "discord", "Global"),
  gh("Reddit", "reddit", "Global"),
  gh("Pinterest", "pinterest", "Global"),
  gh("Robinhood", "robinhood", "Global"),
  gh("Vercel", "vercel", "Global"),
  gh("Anthropic", "anthropic", "Global"),
  gh("Scale AI", "scaleai", "Global"),
  gh("Ramp", "ramp", "Global"),
  gh("Brex", "brex", "Global"),
  gh("MongoDB", "mongodb", "Global"),
  gh("Datadog", "datadog", "Global"),
  gh("Twilio", "twilio", "Global"),
  gh("Okta", "okta", "Global"),
  gh("HashiCorp", "hashicorp", "Global"),
  gh("Grafana Labs", "grafanalabs", "Global"),
  gh("Elastic", "elastic", "Global"),
  gh("HubSpot", "hubspot", "Global"),
  gh("Airtable", "airtable", "Global"),
  gh("Amplitude", "amplitude", "Global"),
  gh("Mixpanel", "mixpanel", "Global"),
  gh("LaunchDarkly", "launchdarkly", "Global"),
  gh("Cockroach Labs", "cockroachlabs", "Global"),
  gh("Retool", "retool", "Global"),
  gh("Webflow", "webflow", "Global"),
  gh("Grammarly", "grammarly", "Global"),
  gh("Duolingo", "duolingo", "Global"),
  gh("Lyft", "lyft", "Global"),
  gh("DoorDash", "doordash", "Global"),
  gh("Instacart", "instacart", "Global"),
  gh("Chime", "chime", "Global"),
  gh("Affirm", "affirm", "Global"),
  gh("Carta", "carta", "Global"),
  gh("Flexport", "flexport", "Global"),
  gh("Faire", "faire", "Global"),
  gh("Toast", "toast", "Global"),
  gh("Klaviyo", "klaviyo", "Global"),
  gh("Wiz", "wizinc", "Global"),
  gh("Snyk", "snyk", "Global"),
  gh("Netlify", "netlify", "Global"),
  gh("Canonical", "canonical", "Global"),
  gh("Wikimedia Foundation", "wikimedia", "Global"),
  gh("Mozilla", "mozilla", "Global"),
  gh("Sourcegraph", "sourcegraph", "Global"),
  gh("dbt Labs", "dbtlabs", "Global"),
  gh("Weights & Biases", "wandb", "Global"),
  gh("Together AI", "togetherai", "Global"),
  gh("Mercury", "mercury", "Global"),
  gh("Gusto", "gusto", "Global"),
  gh("Remote", "remote", "Global"),
  gh("Algolia", "algolia", "Global"),
  gh("Contentful", "contentful", "Global"),
  gh("Checkr", "checkr", "Global"),
  lv("Spotify", "spotify", "Global"),
  lv("Palantir", "palantir", "Global"),
  lv("Netflix", "netflix", "Global"),
  lv("Wealthfront", "wealthfront", "Global"),
  lv("Zoox", "zoox", "Global"),
  lv("Color", "color", "Global"),
  lv("Docker", "docker", "Global"),
  ab("Linear", "Linear", "Global"),
  ab("Notion", "notion", "Global"),
  ab("OpenAI", "openai", "Global"),
  ab("Perplexity", "perplexity", "Global"),
  ab("Supabase", "supabase", "Global"),
  ab("PostHog", "posthog", "Global"),
  ab("Plaid", "plaid", "Global"),
  ab("Cohere", "cohere", "Global"),
  ab("Cursor", "cursor", "Global"),
  ab("Sentry", "sentry", "Global"),
  ab("Vanta", "vanta", "Global"),
  ab("Replit", "replit", "Global"),
  ab("ElevenLabs", "elevenlabs", "Global"),
  ab("Hugging Face", "huggingface", "Global"),
  ab("Mistral AI", "mistral", "Global"),
  ab("Raycast", "raycast", "Global"),
  ab("Temporal", "temporal", "Global"),
  ab("Neon", "neondatabase", "Global"),
  ab("Sanity", "sanity", "Global")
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
