import { Document, Schema, Types, model } from "mongoose";

export interface IReferral extends Document {
  userId: Types.ObjectId;
  jobId?: Types.ObjectId;
  company: string;
  role: string;
  contactName: string;
  contactTitle: string;
  contactEmail: string;
  linkedinUrl: string;
  contactSource: "apollo" | "hunter" | "pattern_fallback" | "none";
  contactConfidence: "High" | "Medium" | "Low" | "None";
  verificationStatus: "verified" | "pattern_mx_valid" | "unverified";
  warning: string;
  persona: "Recruiter" | "Hiring Manager" | "Peer";
  recipientHint: string;
  messagesByPersona: Record<string, string>;
  subject: string;
  messageBody: string;
  status: "Ready" | "Sent" | "Replied" | "FollowUp";
  deliveryMode: "gmail_api" | "dry_run_draft" | "";
  gmailMessageId: string;
  isSent: boolean;
  sentAt?: Date;
  createdAt: Date;
  updatedAt: Date;
}

const ReferralSchema = new Schema<IReferral>(
  {
    userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
    jobId: { type: Schema.Types.ObjectId, ref: "Job", required: false, default: undefined },
    company: { type: String, required: true, trim: true },
    role: { type: String, required: true, trim: true },
    contactName: { type: String, trim: true, default: "" },
    contactTitle: { type: String, trim: true, default: "" },
    contactEmail: { type: String, trim: true, lowercase: true, default: "" },
    linkedinUrl: { type: String, trim: true, default: "" },
    contactSource: {
      type: String,
      enum: ["apollo", "hunter", "pattern_fallback", "none"],
      default: "none"
    },
    contactConfidence: {
      type: String,
      enum: ["High", "Medium", "Low", "None"],
      default: "None"
    },
    verificationStatus: {
      type: String,
      enum: ["verified", "pattern_mx_valid", "unverified"],
      default: "unverified"
    },
    warning: { type: String, trim: true, default: "" },
    persona: {
      type: String,
      enum: ["Recruiter", "Hiring Manager", "Peer"],
      default: "Recruiter"
    },
    recipientHint: { type: String, trim: true, default: "" },
    messagesByPersona: { type: Schema.Types.Mixed, default: {} },
    subject: { type: String, trim: true, default: "" },
    messageBody: { type: String, default: "" },
    status: {
      type: String,
      enum: ["Ready", "Sent", "Replied", "FollowUp"],
      default: "Ready"
    },
    deliveryMode: {
      type: String,
      enum: ["gmail_api", "dry_run_draft", ""],
      default: ""
    },
    gmailMessageId: { type: String, trim: true, default: "" },
    isSent: { type: Boolean, default: false },
    sentAt: { type: Date, default: undefined }
  },
  { timestamps: true, collection: "referrals" }
);

ReferralSchema.index({ userId: 1, status: 1, createdAt: -1 });
ReferralSchema.index({ userId: 1, jobId: 1 });

export const ReferralModel = model<IReferral>("Referral", ReferralSchema);
