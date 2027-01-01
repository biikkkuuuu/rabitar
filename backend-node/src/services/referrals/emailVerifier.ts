import dns from "node:dns/promises";

const PUBLIC_DNS_SERVERS = ["8.8.8.8", "1.1.1.1"];

export interface EmailVerificationSummary {
  mxValid: boolean;
  mxHosts: string[];
}

export interface ConfidenceAssessment {
  verificationStatus: "verified" | "pattern_mx_valid" | "unverified";
  confidence: "High" | "Medium" | "Low";
}

async function resolveMxWithTimeout(
  resolveFn: () => Promise<Array<{ exchange: string; priority: number }>>,
  timeoutMs = 4_000
): Promise<string[]> {
  let timer: NodeJS.Timeout | undefined;
  try {
    const timeout = new Promise<never>((_, reject) => {
      timer = setTimeout(() => reject(new Error("DNS MX timeout")), timeoutMs);
    });
    const records = await Promise.race([resolveFn(), timeout]);
    return records
      .sort((a, b) => a.priority - b.priority)
      .map((r) => r.exchange)
      .filter(Boolean);
  } finally {
    if (timer) clearTimeout(timer);
  }
}

/**
 * Checks domain MX records via DNS (skips raw SMTP port 25 since cloud hosts block it).
 */
export async function verifyDomainMx(domain: string): Promise<EmailVerificationSummary> {
  const cleanDomain = domain.trim().toLowerCase();
  if (!cleanDomain || !/^[a-z0-9.-]+\.[a-z]{2,}$/.test(cleanDomain)) {
    return { mxValid: false, mxHosts: [] };
  }

  try {
    const hosts = await resolveMxWithTimeout(() => dns.resolveMx(cleanDomain));
    if (hosts.length > 0) {
      return { mxValid: true, mxHosts: hosts };
    }
  } catch {
    // Fallback to public DNS resolvers when system c-ares defaults to 127.0.0.1
  }

  try {
    const resolver = new dns.Resolver();
    resolver.setServers(PUBLIC_DNS_SERVERS);
    const hosts = await resolveMxWithTimeout(() => resolver.resolveMx(cleanDomain));
    return { mxValid: hosts.length > 0, mxHosts: hosts };
  } catch {
    return { mxValid: false, mxHosts: [] };
  }
}

export function assessEmailConfidence(options: {
  apiVerified: boolean;
  mxValid: boolean;
  isFallbackPattern: boolean;
}): ConfidenceAssessment {
  if (options.apiVerified && options.mxValid) {
    return { verificationStatus: "verified", confidence: "High" };
  }
  if (options.mxValid && !options.isFallbackPattern) {
    return { verificationStatus: "pattern_mx_valid", confidence: "Medium" };
  }
  return {
    verificationStatus: options.mxValid ? "pattern_mx_valid" : "unverified",
    confidence: "Low"
  };
}
