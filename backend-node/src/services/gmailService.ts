import { OAuth2Client } from "google-auth-library";
import { env } from "../config/env.js";
import type { IUser } from "../models/index.js";

export interface GmailSendResult {
  sentViaGmail: boolean;
  mode: "gmail_api" | "dry_run_draft";
  messageId?: string;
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

function encodeMimeEmailBase64Url(params: {
  from: string;
  to: string;
  subject: string;
  body: string;
}): string {
  const safeSubject = params.subject.replace(/[\r\n]+/g, " ").trim();
  const rawMime = [
    `From: ${params.from}`,
    `To: ${params.to}`,
    `Subject: ${safeSubject}`,
    "MIME-Version: 1.0",
    "Content-Type: text/plain; charset=\"UTF-8\"",
    "",
    params.body
  ].join("\r\n");

  return Buffer.from(rawMime, "utf8")
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

/**
 * Dispatches an approved referral or application email via Gmail API when the user
 * has connected Gmail OAuth (gmail.send scope). Falls back safely to dry-run draft mode otherwise.
 */
export async function sendGmailEmail(params: {
  user: Pick<IUser, "email" | "name" | "isGmailConnected" | "gmailEmail" | "gmailRefreshToken">;
  to: string;
  subject: string;
  body: string;
}): Promise<GmailSendResult> {
  const recipient = params.to.trim();
  if (!recipient || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(recipient)) {
    return {
      sentViaGmail: false,
      mode: "dry_run_draft",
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
        reason: "Unable to refresh Gmail OAuth access token"
      };
    }

    const senderEmail = params.user.gmailEmail?.trim() || params.user.email;
    const fromHeader = params.user.name ? `${params.user.name} <${senderEmail}>` : senderEmail;
    const raw = encodeMimeEmailBase64Url({
      from: fromHeader,
      to: recipient,
      subject: params.subject,
      body: params.body
    });

    const res = await fetch("https://gmail.googleapis.com/gmail/v1/users/me/messages/send", {
      method: "POST",
      signal: AbortSignal.timeout(10_000),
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
        reason: `Gmail API HTTP ${res.status}: ${errText.slice(0, 160)}`
      };
    }

    const json = (await res.json()) as { id?: string };
    return {
      sentViaGmail: true,
      mode: "gmail_api",
      messageId: json.id
    };
  } catch (err) {
    return {
      sentViaGmail: false,
      mode: "dry_run_draft",
      reason: (err as Error).message
    };
  }
}
