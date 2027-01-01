import { Router } from "express";
import { Types } from "mongoose";
import { z } from "zod";
import {
  JobModel,
  ReferralModel,
  UserModel,
  type IDiscoveredContact,
  type IReferral
} from "../models/index.js";
import { requireAuth, type AuthenticatedRequest } from "../middleware/auth.js";
import { validateBody } from "../middleware/validate.js";
import { generateAiResponse } from "../services/aiRouter.js";
import { loadUserResumePdfAttachment, sendGmailEmail } from "../services/gmailService.js";
import {
  buildOutreachDrafterPrompt,
  generateDeterministicFallbackOutreach,
  type OutreachPersona
} from "../services/outreachPrompts.js";
import { discoverCompanyContacts } from "../services/referrals/contactDiscoveryService.js";

const VALID_STATUSES = ["Ready", "Sent", "Replied", "FollowUp"] as const;

const generateOutreachSchema = z
  .object({
    jobId: z.string().trim().optional(),
    company: z.string().trim().max(240).optional(),
    role: z.string().trim().max(240).optional()
  })
  .refine((val) => Boolean(val.jobId || (val.company && val.role)), {
    message: "Provide either 'jobId' or both 'company' and 'role'"
  });

const sendReferralSchema = z.object({
  persona: z.enum(["Recruiter", "Hiring Manager", "Peer"]).optional(),
  subject: z.string().trim().max(240).optional(),
  messageBody: z.string().trim().max(5000).optional()
});

function parseJsonObject(raw: string): Record<string, unknown> | null {
  try {
    const cleaned = raw.replace(/^```json\s*/i, "").replace(/```$/i, "").trim();
    const parsed = JSON.parse(cleaned);
    return parsed && typeof parsed === "object" ? (parsed as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

function pickContactForPersona(
  contacts: IDiscoveredContact[],
  persona: OutreachPersona
): IDiscoveredContact | undefined {
  return contacts.find((c) => c.persona === persona) ?? contacts[0];
}

function serializeReferral(ref: IReferral) {
  return {
    id: String(ref._id),
    jobId: ref.jobId ? String(ref.jobId) : null,
    company: ref.company,
    role: ref.role,
    contactName: ref.contactName,
    contactTitle: ref.contactTitle,
    contactEmail: ref.contactEmail,
    linkedinUrl: ref.linkedinUrl,
    contactSource: ref.contactSource,
    contactConfidence: ref.contactConfidence,
    verificationStatus: ref.verificationStatus,
    warning: ref.warning,
    persona: ref.persona,
    recipientHint: ref.recipientHint,
    messagesByPersona: ref.messagesByPersona,
    subject: ref.subject,
    messageBody: ref.messageBody,
    status: ref.status,
    deliveryMode: ref.deliveryMode,
    gmailMessageId: ref.gmailMessageId,
    isSent: ref.isSent,
    sentAt: ref.sentAt?.toISOString() ?? null,
    createdAt: ref.createdAt.toISOString()
  };
}

export const outreachRouter = Router();

outreachRouter.post(
  "/generate",
  requireAuth,
  validateBody(generateOutreachSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const body = req.body as z.infer<typeof generateOutreachSchema>;
      const userId = req.authUser!.userId;

      const user = await UserModel.findById(userId).lean();
      if (!user) {
        res.status(404).json({ error: "User not found" });
        return;
      }

      let jobDoc = null;
      if (body.jobId && Types.ObjectId.isValid(body.jobId)) {
        jobDoc = await JobModel.findById(body.jobId).lean();
      }

      const company = (jobDoc?.company || body.company || "").trim();
      const role = (jobDoc?.title || body.role || "").trim();
      if (!company || !role) {
        res.status(404).json({ error: "Target job/company not found" });
        return;
      }

      const discovery = await discoverCompanyContacts(company);
      const recruiterContact = pickContactForPersona(discovery.contacts, "Recruiter");
      const managerContact = pickContactForPersona(discovery.contacts, "Hiring Manager");
      const peerContact = pickContactForPersona(discovery.contacts, "Peer");

      const primaryContact = recruiterContact ?? discovery.contacts[0];
      const fallback = generateDeterministicFallbackOutreach(
        user,
        jobDoc ?? { title: role, company },
        primaryContact?.name
      );

      const personas: OutreachPersona[] = ["Recruiter", "Hiring Manager", "Peer"];
      const messagesByPersona: Record<OutreachPersona, string> = { ...fallback };
      let subject = `Referral request: ${role} at ${company} — ${user.name || "Candidate"}`;
      let modelUsed = "deterministic-fallback";

      // Route across Gemini -> Groq -> OpenRouter -> deterministic fallback
      await Promise.all(
        personas.map(async (persona) => {
          const contact =
            persona === "Recruiter"
              ? recruiterContact
              : persona === "Hiring Manager"
                ? managerContact
                : peerContact;
          const promptBundle = buildOutreachDrafterPrompt(
            user,
            jobDoc ?? { title: role, company },
            persona,
            contact?.name
          );
          const aiRes = await generateAiResponse({
            task: "draft",
            systemInstruction: promptBundle.systemInstruction,
            prompt: promptBundle.userPrompt,
            temperature: 0.4,
            maxTokens: 380,
            jsonMode: true,
            validateJson: (obj) =>
              Boolean(
                obj && typeof obj === "object" && typeof (obj as Record<string, unknown>).emailBody === "string"
              )
          });
          const parsed = aiRes ? parseJsonObject(aiRes.text) : null;
          if (typeof parsed?.emailBody === "string" && parsed.emailBody.trim()) {
            messagesByPersona[persona] = parsed.emailBody.trim();
            modelUsed = aiRes!.providerUsed;
            if (persona === "Recruiter" && typeof parsed.subject === "string" && parsed.subject.trim()) {
              subject = parsed.subject.trim();
            }
          }
        })
      );

      const recipientHint = primaryContact
        ? `${primaryContact.name} · ${primaryContact.title} (${primaryContact.email})`
        : discovery.warning || `No verified contact found at ${company} yet`;

      const referral = await ReferralModel.create({
        userId,
        jobId: jobDoc?._id,
        company,
        role,
        contactName: primaryContact?.name || "",
        contactTitle: primaryContact?.title || "",
        contactEmail: primaryContact?.email || "",
        linkedinUrl: primaryContact?.linkedinUrl || "",
        contactSource: primaryContact?.source ?? "none",
        contactConfidence: primaryContact?.confidence ?? "None",
        verificationStatus: primaryContact?.verificationStatus ?? "unverified",
        warning: discovery.warning ?? "",
        persona: "Recruiter",
        recipientHint,
        messagesByPersona,
        subject,
        messageBody: messagesByPersona.Recruiter,
        status: "Ready",
        isSent: false
      });

      res.status(201).json({
        ...serializeReferral(referral),
        domain: discovery.companyDomain,
        mxValid: discovery.mxValid,
        cacheHit: discovery.cacheHit,
        contacts: discovery.contacts,
        modelUsed
      });
    } catch (err) {
      next(err);
    }
  }
);

export const referralsRouter = Router();

referralsRouter.get("/", requireAuth, async (req: AuthenticatedRequest, res, next) => {
  try {
    const userId = req.authUser!.userId;
    const statusQuery = typeof req.query.status === "string" ? req.query.status.trim() : "";

    const filter: Record<string, unknown> = { userId };
    if (statusQuery && VALID_STATUSES.includes(statusQuery as (typeof VALID_STATUSES)[number])) {
      filter.status = statusQuery;
    }

    const docs = await ReferralModel.find(filter).sort({ createdAt: -1 });
    const countsByStatus: Record<string, number> = {
      Ready: 0,
      Sent: 0,
      Replied: 0,
      FollowUp: 0
    };
    const items = docs.map((d) => {
      countsByStatus[d.status] = (countsByStatus[d.status] ?? 0) + 1;
      return serializeReferral(d);
    });

    res.json({
      items,
      countsByStatus,
      total: items.length
    });
  } catch (err) {
    next(err);
  }
});

referralsRouter.post(
  "/:id/send",
  requireAuth,
  validateBody(sendReferralSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const rawId = req.params.id;
      const referralId = Array.isArray(rawId) ? rawId[0] : rawId;
      if (!Types.ObjectId.isValid(referralId)) {
        res.status(400).json({ error: "Invalid referral id" });
        return;
      }

      const body = req.body as z.infer<typeof sendReferralSchema>;
      const userId = req.authUser!.userId;
      const [referral, user] = await Promise.all([
        ReferralModel.findOne({ _id: referralId, userId }),
        UserModel.findById(userId)
      ]);
      if (!referral) {
        res.status(404).json({ error: "Referral draft not found" });
        return;
      }

      if (body.persona) referral.persona = body.persona;
      if (body.subject !== undefined) referral.subject = body.subject;
      if (body.messageBody !== undefined) {
        referral.messageBody = body.messageBody;
      } else if (body.persona && referral.messagesByPersona?.[body.persona]) {
        referral.messageBody = referral.messagesByPersona[body.persona];
      }

      const gmailResult = user
        ? await sendGmailEmail({
            user,
            to: referral.contactEmail,
            subject: referral.subject || `Referral request: ${referral.role} at ${referral.company}`,
            body: referral.messageBody,
            attachment: await loadUserResumePdfAttachment(user)
          })
        : { sentViaGmail: false, mode: "dry_run_draft" as const, hasAttachment: false, reason: "User not found" };

      referral.deliveryMode = gmailResult.mode;
      referral.gmailMessageId = gmailResult.messageId ?? "";
      referral.status = "Sent";
      referral.isSent = true;
      referral.sentAt = new Date();
      const updated = await referral.save();

      res.json({
        ...serializeReferral(updated),
        hasAttachment: Boolean(gmailResult.hasAttachment),
        gmailDispatchReason: gmailResult.reason ?? null
      });
    } catch (err) {
      next(err);
    }
  }
);
