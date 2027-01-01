import { env } from "../config/env.js";

export interface FcmNotificationPayload {
  token: string;
  title: string;
  body: string;
  type: "high_match_job" | "application_update";
  jobId?: string;
  applicationId?: string;
}

export async function sendFcmPushNotification(
  payload: FcmNotificationPayload
): Promise<{ sent: boolean; mode: "fcm_api" | "stub_unconfigured"; reason?: string }> {
  if (!payload.token.trim()) {
    return { sent: false, mode: "stub_unconfigured", reason: "User has no registered FCM token" };
  }
  const serverKey = env.FCM_SERVER_KEY.trim();
  if (!serverKey) {
    return { sent: false, mode: "stub_unconfigured", reason: "FCM_SERVER_KEY not configured" };
  }

  try {
    const res = await fetch("https://fcm.googleapis.com/fcm/send", {
      method: "POST",
      signal: AbortSignal.timeout(8_000),
      headers: {
        Authorization: `key=${serverKey}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        to: payload.token.trim(),
        notification: {
          title: payload.title,
          body: payload.body
        },
        data: {
          type: payload.type,
          ...(payload.jobId ? { jobId: payload.jobId } : {}),
          ...(payload.applicationId ? { applicationId: payload.applicationId } : {})
        }
      })
    });
    if (!res.ok) {
      return { sent: false, mode: "fcm_api", reason: `FCM HTTP ${res.status}` };
    }
    return { sent: true, mode: "fcm_api" };
  } catch (err) {
    return { sent: false, mode: "fcm_api", reason: (err as Error).message };
  }
}
