import { GetObjectCommand, PutObjectCommand, S3Client } from "@aws-sdk/client-s3";
import crypto from "node:crypto";
import fs from "node:fs/promises";
import path from "node:path";
import { env } from "../config/env.js";

export interface StoredFileResult {
  storageKey: string;
  url: string;
  provider: "r2" | "local";
}

function sanitizeFileName(name: string): string {
  const base = path.basename(name).replace(/[^a-zA-Z0-9._-]/g, "_");
  return base.slice(0, 120) || "resume.pdf";
}

function isR2Configured(): boolean {
  return Boolean(
    env.R2_ACCOUNT_ID.trim() &&
      env.R2_ACCESS_KEY_ID.trim() &&
      env.R2_SECRET_ACCESS_KEY.trim() &&
      env.R2_BUCKET_NAME.trim()
  );
}

function createR2Client(): S3Client {
  const accountId = env.R2_ACCOUNT_ID.trim();
  return new S3Client({
    region: "auto",
    endpoint: `https://${accountId}.r2.cloudflarestorage.com`,
    credentials: {
      accessKeyId: env.R2_ACCESS_KEY_ID.trim(),
      secretAccessKey: env.R2_SECRET_ACCESS_KEY.trim()
    }
  });
}

export async function storeResumeFile(
  userId: string,
  originalName: string,
  buffer: Buffer,
  contentType = "application/pdf"
): Promise<StoredFileResult> {
  const safeName = sanitizeFileName(originalName);
  const uniquePrefix = `${Date.now()}_${crypto.randomBytes(4).toString("hex")}`;
  const fileName = `${uniquePrefix}_${safeName}`;
  const storageKey = `resumes/${userId}/${fileName}`;

  if (isR2Configured()) {
    const client = createR2Client();
    await client.send(
      new PutObjectCommand({
        Bucket: env.R2_BUCKET_NAME.trim(),
        Key: storageKey,
        Body: buffer,
        ContentType: contentType
      })
    );

    const publicBase = (env.R2_PUBLIC_URL || env.R2_PUBLIC_BASE_URL).trim().replace(/\/+$/, "");
    const url = publicBase ? `${publicBase}/${storageKey}` : `r2://${env.R2_BUCKET_NAME.trim()}/${storageKey}`;
    return {
      storageKey,
      url,
      provider: "r2"
    };
  }

  // Fallback to local disk when Cloudflare R2 env vars are not configured
  const localDir = path.resolve(process.cwd(), "uploads", "resumes", userId);
  await fs.mkdir(localDir, { recursive: true });
  await fs.writeFile(path.join(localDir, fileName), buffer);

  return {
    storageKey,
    url: `/${storageKey}`,
    provider: "local"
  };
}

export async function readStoredResumeBuffer(storageKey: string): Promise<Buffer | null> {
  const cleanKey = storageKey.trim().replace(/^\/+/, "");
  if (!cleanKey) return null;

  if (isR2Configured()) {
    try {
      const client = createR2Client();
      const res = await client.send(
        new GetObjectCommand({
          Bucket: env.R2_BUCKET_NAME.trim(),
          Key: cleanKey
        })
      );
      if (res.Body) {
        const bytes = await res.Body.transformToByteArray();
        return Buffer.from(bytes);
      }
    } catch {
      // Fall through to local disk check if file was stored before R2 was enabled
    }
  }

  try {
    const localPath = path.resolve(process.cwd(), "uploads", cleanKey);
    const uploadsRoot = path.resolve(process.cwd(), "uploads");
    if (!localPath.startsWith(uploadsRoot + path.sep)) {
      return null;
    }
    return await fs.readFile(localPath);
  } catch {
    return null;
  }
}
