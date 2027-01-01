import { normalizeCompanyKey } from "../../utils/jobNormalizer.js";

const KNOWN_DOMAINS: Record<string, string> = {
  razorpay: "razorpay.com",
  groww: "groww.in",
  cred: "cred.club",
  meesho: "meesho.com",
  swiggy: "swiggy.in",
  zomato: "zomato.com",
  flipkart: "flipkart.com",
  paytm: "paytm.com",
  stripe: "stripe.com",
  databricks: "databricks.com",
  discord: "discord.com",
  figma: "figma.com",
  notion: "makenotion.com",
  linear: "linear.app",
  openai: "openai.com",
  anthropic: "anthropic.com",
  vercel: "vercel.com",
  supabase: "supabase.com",
  cloudflare: "cloudflare.com",
  gitlab: "gitlab.com"
};

interface ClearbitSuggestion {
  name?: string;
  domain?: string;
}

export async function resolveCompanyDomain(companyName: string): Promise<string> {
  const key = normalizeCompanyKey(companyName);
  if (key && KNOWN_DOMAINS[key]) {
    return KNOWN_DOMAINS[key];
  }

  const trimmed = companyName.trim();
  if (trimmed) {
    try {
      const url = `https://autocomplete.clearbit.com/v1/companies/suggest?query=${encodeURIComponent(
        trimmed
      )}`;
      const res = await fetch(url, {
        method: "GET",
        signal: AbortSignal.timeout(4_000),
        headers: { Accept: "application/json" }
      });
      if (res.ok) {
        const suggestions = (await res.json()) as ClearbitSuggestion[];
        if (Array.isArray(suggestions) && suggestions.length > 0) {
          const domain = suggestions[0]?.domain?.trim().toLowerCase();
          if (domain && /^[a-z0-9.-]+\.[a-z]{2,}$/.test(domain)) {
            return domain;
          }
        }
      }
    } catch {
      // Safe deterministic fallback below when Clearbit is unavailable/blocked
    }
  }

  const fallbackSlug = key || "company";
  return `${fallbackSlug}.com`;
}
