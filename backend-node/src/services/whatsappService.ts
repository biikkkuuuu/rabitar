import { env } from "../config/env.js";

export interface WhatsAppAlertPayload {
  toPhone: string;
  candidateName?: string;
  jobTitle: string;
  company: string;
  matchScore: number;
  jobId: string;
}

export interface WhatsAppCommand {
  action: "like" | "skip";
  jobId?: string;
}

function normalizeWhatsAppPhone(phone: string): string {
  const digits = phone.replace(/[^\d]/g, "");
  if (digits.length === 10) return `91${digits}`;
  return digits;
}

/**
 * Sends a high-match job alert via Meta WhatsApp Cloud API when WHATSAPP_TOKEN &
 * WHATSAPP_PHONE_NUMBER_ID are configured. Safe stub otherwise.
 */
export async function sendWhatsAppJobAlert(
  payload: WhatsAppAlertPayload
): Promise<{ sent: boolean; mode: "whatsapp_cloud" | "stub_unconfigured"; messageId?: string; reason?: string }> {
  const token = env.WHATSAPP_TOKEN.trim();
  const phoneNumberId = env.WHATSAPP_PHONE_NUMBER_ID.trim();
  const to = normalizeWhatsAppPhone(payload.toPhone);

  if (!to) {
    return { sent: false, mode: "stub_unconfigured", reason: "Recipient phone missing" };
  }
  if (!token || !phoneNumberId) {
    return {
      sent: false,
      mode: "stub_unconfigured",
      reason: "WHATSAPP_TOKEN or WHATSAPP_PHONE_NUMBER_ID not configured"
    };
  }

  const textBody = [
    `Hi ${payload.candidateName || "there"}, new ${payload.matchScore}% match on Rabitar:`,
    `${payload.jobTitle} at ${payload.company}`,
    `Reply: APPROVE ${payload.jobId} to queue Auto apply, or SKIP ${payload.jobId}.`
  ].join("\n");

  try {
    const res = await fetch(
      `https://graph.facebook.com/v20.0/${encodeURIComponent(phoneNumberId)}/messages`,
      {
        method: "POST",
        signal: AbortSignal.timeout(10_000),
        headers: {
          Authorization: `Bearer ${token}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          messaging_product: "whatsapp",
          to,
          type: "text",
          text: { body: textBody }
        })
      }
    );
    if (!res.ok) {
      return { sent: false, mode: "whatsapp_cloud", reason: `WhatsApp API HTTP ${res.status}` };
    }
    const json = (await res.json()) as { messages?: Array<{ id?: string }> };
    return {
      sent: true,
      mode: "whatsapp_cloud",
      messageId: json.messages?.[0]?.id
    };
  } catch (err) {
    return { sent: false, mode: "whatsapp_cloud", reason: (err as Error).message };
  }
}

export function parseWhatsAppReplyCommand(rawText: string): WhatsAppCommand | null {
  const clean = rawText.trim();
  if (!clean) return null;

  const approveMatch = clean.match(/^(?:APPROVE|YES|APPLY)\b(?:\s+([a-f0-9]{24}))?/i);
  if (approveMatch) {
    return { action: "like", jobId: approveMatch[1] };
  }

  const skipMatch = clean.match(/^(?:SKIP|NO|PASS)\b(?:\s+([a-f0-9]{24}))?/i);
  if (skipMatch) {
    return { action: "skip", jobId: skipMatch[1] };
  }

  return null;
}
