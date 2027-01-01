import crypto from "node:crypto";
import fs from "node:fs/promises";
import path from "node:path";
import { env } from "../config/env.js";

export interface StoredFileResult {
  storageKey: string;
  url: string;
  provider: "r2_ready" | "local";
}

function sanitizeFileName(name: string): string {
  const base = path.basename(name).replace(/[^a-zA-Z0-9._-]/g, "_");
  return base.slice(0, 120) || "resume.pdf";
}

export async function storeResumeFile(
  userId: string,
  originalName: string,
  buffer: Buffer
): Promise<StoredFileResult> {
  const safeName = sanitizeFileName(originalName);
  const uniquePrefix = `${Date.now()}_${crypto.randomBytes(4).toString("hex")}`;
  const storageKey = `resumes/${userId}/${uniquePrefix}_${safeName}`;

  // Save local copy for immediate dev access; swap in @aws-sdk/client-s3 PutObjectCommand for live R2
  const localDir = path.resolve(process.cwd(), "uploads", "resumes", userId);
  await fs.mkdir(localDir, { recursive: true });
  await fs.writeFile(path.join(localDir, `${uniquePrefix}_${safeName}`), buffer);

  const hasR2 = Boolean(env.R2_ACCOUNT_ID && env.R2_BUCKET_NAME);
  if (hasR2 && env.R2_PUBLIC_BASE_URL) {
    const cleanBase = env.R2_PUBLIC_BASE_URL.replace(/\/+$/, "");
    return {
      storageKey,
      url: `${cleanBase}/${storageKey}`,
      provider: "r2_ready"
    };
  }

  return {
    storageKey,
    url: `/${storageKey}`,
    provider: "local"
  };
}
