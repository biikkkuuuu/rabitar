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
  persona: "Recruiter" | "Hiring Manager" | "Peer";
  recipientHint: string;
  messagesByPersona: Record<string, string>;
  subject: string;
  messageBody: string;
  status: "Ready" | "Sent" | "Replied" | "FollowUp";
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
    isSent: { type: Boolean, default: false },
    sentAt: { type: Date, default: undefined }
  },
  { timestamps: true, collection: "referrals" }
);

ReferralSchema.index({ userId: 1, status: 1, createdAt: -1 });
ReferralSchema.index({ userId: 1, jobId: 1 });

export const ReferralModel = model<IReferral>("Referral", ReferralSchema);
