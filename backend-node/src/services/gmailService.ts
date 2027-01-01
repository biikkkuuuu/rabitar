import crypto from "node:crypto";
import path from "node:path";
import { OAuth2Client } from "google-auth-library";
import { env } from "../config/env.js";
import type { IUser } from "../models/index.js";
import { readStoredResumeBuffer } from "./storage.js";

export interface GmailAttachment {
  filename: string;
  contentType?: string;
  content: Buffer;
}

export interface GmailSendResult {
  sentViaGmail: boolean;
  mode: "gmail_api" | "dry_run_draft";
  messageId?: string;
  hasAttachment?: boolean;
  reason?: string;
}

function createOAuthClient(): OAuth2Client {
  return new OAuth2Client(
    env.GOOGLE_CLIENT_ID || undefined,
    env.GOOGLE_CLIENT_SECRET || undefined,
    env.GOOGLE_OAUTH_REDIRECT_URI || undefined
  );
}

export async function exchangeGmailAuthCode(
  authCode: string
): Promise<{ refreshToken: string; accessToken: string }> {
  if (!env.GOOGLE_CLIENT_ID.trim() || !env.GOOGLE_CLIENT_SECRET.trim()) {
    throw new Error("GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET must be set to connect Gmail OAuth");
  }
  const client = createOAuthClient();
  const { tokens } = await client.getToken(authCode);
  if (!tokens.refresh_token) {
    throw new Error("Google OAuth did not return a refresh_token (ensure access_type=offline & prompt=consent)");
  }
  return {
    refreshToken: tokens.refresh_token,
    accessToken: tokens.access_token || ""
  };
}

function wrapBase64(b64: string, lineLength = 76): string {
  const lines: string[] = [];
  for (let i = 0; i < b64.length; i += lineLength) {
    lines.push(b64.slice(i, i + lineLength));
  }
  return lines.join("\r\n");
}

function sanitizeHeaderValue(value: string): string {
  return value.replace(/[\r\n]+/g, " ").trim();
}

export function buildMimeEmailBase64Url(params: {
  from: string;
  to: string;
  subject: string;
  body: string;
  attachment?: GmailAttachment;
}): string {
  const safeFrom = sanitizeHeaderValue(params.from);
  const safeTo = sanitizeHeaderValue(params.to);
  const safeSubject = sanitizeHeaderValue(params.subject);

  if (!params.attachment || params.attachment.content.length === 0) {
    const rawTextMime = [
      `From: ${safeFrom}`,
      `To: ${safeTo}`,
      `Subject: ${safeSubject}`,
      "MIME-Version: 1.0",
      "Content-Type: text/plain; charset=\"UTF-8\"",
      "",
      params.body
    ].join("\r\n");

    return Buffer.from(rawTextMime, "utf8")
      .toString("base64")
      .replace(/\+/g, "-")
      .replace(/\//g, "_")
      .replace(/=+$/g, "");
  }

  const boundary = `----=_Rabitar_MIME_${crypto.randomBytes(8).toString("hex")}`;
  const safeFilename =
    path.basename(params.attachment.filename).replace(/["\r\n\\]/g, "_") || "resume.pdf";
  const contentType = sanitizeHeaderValue(params.attachment.contentType || "application/pdf");
  const encodedAttachment = wrapBase64(params.attachment.content.toString("base64"));

  const rawMultipartMime = [
    `From: ${safeFrom}`,
    `To: ${safeTo}`,
    `Subject: ${safeSubject}`,
    "MIME-Version: 1.0",
    `Content-Type: multipart/mixed; boundary="${boundary}"`,
    "",
    `--${boundary}`,
    "Content-Type: text/plain; charset=\"UTF-8\"",
    "Content-Transfer-Encoding: 8bit",
    "",
    params.body,
    "",
    `--${boundary}`,
    `Content-Type: ${contentType}; name="${safeFilename}"`,
    "Content-Transfer-Encoding: base64",
    `Content-Disposition: attachment; filename="${safeFilename}"`,
    "",
    encodedAttachment,
    `--${boundary}--`,
    ""
  ].join("\r\n");

  return Buffer.from(rawMultipartMime, "utf8")
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

export async function loadUserResumePdfAttachment(
  user: Pick<IUser, "resumeName" | "resumeStorageKey">
): Promise<GmailAttachment | undefined> {
  const key = user.resumeStorageKey?.trim();
  const filename = user.resumeName?.trim() || "resume.pdf";
  if (!key) return undefined;
  const ext = path.extname(filename || key).toLowerCase();
  if (ext && ext !== ".pdf") return undefined;

  const buffer = await readStoredResumeBuffer(key);
  if (!buffer || buffer.length === 0 || buffer.length > 5 * 1024 * 1024) {
    return undefined;
  }

  return {
    filename: filename.toLowerCase().endsWith(".pdf") ? filename : `${filename}.pdf`,
    contentType: "application/pdf",
    content: buffer
  };
}

/**
 * Dispatches an approved referral or application email via Gmail API when the user
 * has connected Gmail OAuth (gmail.send scope). Supports optional PDF attachment
 * via multipart/mixed MIME and falls back safely to dry-run draft mode otherwise.
 */
export async function sendGmailEmail(params: {
  user: Pick<IUser, "email" | "name" | "isGmailConnected" | "gmailEmail" | "gmailRefreshToken">;
  to: string;
  subject: string;
  body: string;
  attachment?: GmailAttachment;
}): Promise<GmailSendResult> {
  const hasAttachment = Boolean(params.attachment && params.attachment.content.length > 0);
  const recipient = params.to.trim();
  if (!recipient || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(recipient)) {
    return {
      sentViaGmail: false,
      mode: "dry_run_draft",
      hasAttachment,
      reason: "No valid recipient email address for automatic Gmail dispatch"
    };
  }

  if (
    !params.user.isGmailConnected ||
    !params.user.gmailRefreshToken?.trim() ||
    !env.GOOGLE_CLIENT_ID.trim() ||
    !env.GOOGLE_CLIENT_SECRET.trim()
  ) {
    return {
      sentViaGmail: false,
      mode: "dry_run_draft",
      hasAttachment,
      reason: "Gmail OAuth not connected or Google OAuth credentials missing"
    };
  }

  try {
    const client = createOAuthClient();
    client.setCredentials({ refresh_token: params.user.gmailRefreshToken.trim() });
    const accessTokenRes = await client.getAccessToken();
    const accessToken = accessTokenRes?.token;
    if (!accessToken) {
      return {
        sentViaGmail: false,
        mode: "dry_run_draft",
        hasAttachment,
        reason: "Unable to refresh Gmail OAuth access token"
      };
    }

    const senderEmail = params.user.gmailEmail?.trim() || params.user.email;
    const fromHeader = params.user.name ? `${params.user.name} <${senderEmail}>` : senderEmail;
    const raw = buildMimeEmailBase64Url({
      from: fromHeader,
      to: recipient,
      subject: params.subject,
      body: params.body,
      attachment: params.attachment
    });

    const res = await fetch("https://gmail.googleapis.com/gmail/v1/users/me/messages/send", {
      method: "POST",
      signal: AbortSignal.timeout(15_000),
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({ raw })
    });

    if (!res.ok) {
      const errText = await res.text().catch(() => "");
      return {
        sentViaGmail: false,
        mode: "dry_run_draft",
        hasAttachment,
        reason: `Gmail API HTTP ${res.status}: ${errText.slice(0, 160)}`
      };
    }

    const json = (await res.json()) as { id?: string };
    return {
      sentViaGmail: true,
      mode: "gmail_api",
      messageId: json.id,
      hasAttachment
    };
  } catch (err) {
    return {
      sentViaGmail: false,
      mode: "dry_run_draft",
      hasAttachment,
      reason: (err as Error).message
    };
  }
}
