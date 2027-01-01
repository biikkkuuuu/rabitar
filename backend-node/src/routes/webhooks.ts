import { Router } from "express";
import { Types } from "mongoose";
import { env } from "../config/env.js";
import { ApplicationModel, JobModel, UserModel, UserSwipeModel } from "../models/index.js";
import { parseWhatsAppReplyCommand } from "../services/whatsappService.js";

const router = Router();

interface InboundMessage {
  fromPhone: string;
  body: string;
}

function extractInboundMessages(payload: unknown): InboundMessage[] {
  if (!payload || typeof payload !== "object") return [];
  const obj = payload as Record<string, unknown>;

  // Twilio webhook shape
  if (typeof obj.Body === "string" && typeof obj.From === "string") {
    return [
      {
        fromPhone: obj.From.replace(/^whatsapp:/i, "").trim(),
        body: obj.Body.trim()
      }
    ];
  }

  // Meta WhatsApp Cloud API webhook shape
  const entries = Array.isArray(obj.entry) ? obj.entry : [];
  const out: InboundMessage[] = [];
  for (const entry of entries) {
    const changes = Array.isArray((entry as Record<string, unknown>)?.changes)
      ? ((entry as Record<string, unknown>).changes as Array<Record<string, unknown>>)
      : [];
    for (const change of changes) {
      const value = (change.value as Record<string, unknown>) ?? {};
      const messages = Array.isArray(value.messages)
        ? (value.messages as Array<Record<string, unknown>>)
        : [];
      for (const msg of messages) {
        const from = typeof msg.from === "string" ? msg.from.trim() : "";
        const textObj = msg.text as Record<string, unknown> | undefined;
        const buttonObj = msg.button as Record<string, unknown> | undefined;
        const interactiveObj = msg.interactive as Record<string, unknown> | undefined;
        const btnReply = interactiveObj?.button_reply as Record<string, unknown> | undefined;

        const body =
          (typeof textObj?.body === "string" && textObj.body) ||
          (typeof buttonObj?.payload === "string" && buttonObj.payload) ||
          (typeof buttonObj?.text === "string" && buttonObj.text) ||
          (typeof btnReply?.id === "string" && btnReply.id) ||
          (typeof btnReply?.title === "string" && btnReply.title) ||
          "";

        if (from && body) {
          out.push({ fromPhone: from, body: body.trim() });
        }
      }
    }
  }
  return out;
}

function phoneTailDigits(phone: string): string {
  const digits = phone.replace(/[^\d]/g, "");
  return digits.length >= 10 ? digits.slice(-10) : digits;
}

// Meta Cloud API webhook verification handshake
router.get("/whatsapp", (req, res) => {
  const mode = typeof req.query["hub.mode"] === "string" ? req.query["hub.mode"] : "";
  const token = typeof req.query["hub.verify_token"] === "string" ? req.query["hub.verify_token"] : "";
  const challenge = typeof req.query["hub.challenge"] === "string" ? req.query["hub.challenge"] : "";

  const expectedToken = env.WHATSAPP_VERIFY_TOKEN.trim();
  if (mode === "subscribe" && expectedToken && token === expectedToken) {
    res.status(200).send(challenge);
    return;
  }
  res.status(403).json({ error: "WhatsApp webhook verification failed" });
});

// Inbound WhatsApp approval / skip loop (Meta Cloud API & Twilio compatible)
router.post("/whatsapp", async (req, res, next) => {
  try {
    const messages = extractInboundMessages(req.body);
    const actions: Array<{ from: string; action: string; jobId?: string; status: string }> = [];

    for (const msg of messages) {
      const cmd = parseWhatsAppReplyCommand(msg.body);
      if (!cmd) {
        actions.push({ from: msg.fromPhone, action: "ignored", status: "unrecognized_command" });
        continue;
      }

      const tail = phoneTailDigits(msg.fromPhone);
      if (!tail) {
        actions.push({ from: msg.fromPhone, action: cmd.action, status: "invalid_phone" });
        continue;
      }

      const user = await UserModel.findOne({
        phone: new RegExp(`${tail}$`)
      });
      if (!user) {
        actions.push({ from: msg.fromPhone, action: cmd.action, status: "user_not_found" });
        continue;
      }

      let targetJob =
        cmd.jobId && Types.ObjectId.isValid(cmd.jobId)
          ? await JobModel.findById(cmd.jobId)
          : null;

      if (!targetJob) {
        const swipedIds = (await UserSwipeModel.find({ userId: user._id }).select("jobId").lean()).map(
          (s) => s.jobId
        );
        targetJob = await JobModel.findOne({
          isActive: true,
          ...(swipedIds.length > 0 ? { _id: { $nin: swipedIds } } : {})
        }).sort({ postedAt: -1 });
      }

      if (!targetJob) {
        actions.push({ from: msg.fromPhone, action: cmd.action, status: "no_target_job" });
        continue;
      }

      await UserSwipeModel.findOneAndUpdate(
        { userId: user._id, jobId: targetJob._id },
        { $set: { action: cmd.action, swipedAt: new Date() } },
        { upsert: true, new: true }
      );

      if (cmd.action === "like") {
        await ApplicationModel.findOneAndUpdate(
          { userId: user._id, jobId: targetJob._id },
          {
            $setOnInsert: {
              userId: user._id,
              jobId: targetJob._id,
              company: targetJob.company,
              role: targetJob.title,
              stage: "Ready",
              tailoredCvUrl: user.resumeUrl || "",
              sentVia: "gmail"
            }
          },
          { upsert: true, new: true }
        );
      }

      actions.push({
        from: msg.fromPhone,
        action: cmd.action,
        jobId: String(targetJob._id),
        status: "processed"
      });
    }

    res.status(200).json({
      status: "ok",
      processed: actions.length,
      actions
    });
  } catch (err) {
    next(err);
  }
});

export default router;
