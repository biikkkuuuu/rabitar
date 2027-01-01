import { Document, Schema, Types, model } from "mongoose";

export interface IApplication extends Document {
  userId: Types.ObjectId;
  jobId: Types.ObjectId;
  company: string;
  role: string;
  stage: "Filling" | "Ready" | "Applied" | "Interview" | "Offer" | "Rejected";
  tailoredCvUrl: string;
  emailSubject: string;
  emailDraft: string;
  sentVia: "gmail" | "external_form" | "manual";
  appliedAt?: Date;
  createdAt: Date;
  updatedAt: Date;
}

const ApplicationSchema = new Schema<IApplication>(
  {
    userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
    jobId: { type: Schema.Types.ObjectId, ref: "Job", required: true },
    company: { type: String, required: true, trim: true },
    role: { type: String, required: true, trim: true },
    stage: {
      type: String,
      enum: ["Filling", "Ready", "Applied", "Interview", "Offer", "Rejected"],
      default: "Filling"
    },
    tailoredCvUrl: { type: String, trim: true, default: "" },
    emailSubject: { type: String, trim: true, default: "" },
    emailDraft: { type: String, default: "" },
    sentVia: {
      type: String,
      enum: ["gmail", "external_form", "manual"],
      default: "gmail"
    },
    appliedAt: { type: Date, default: undefined }
  },
  { timestamps: true, collection: "applications" }
);

ApplicationSchema.index({ userId: 1, jobId: 1 }, { unique: true });
ApplicationSchema.index({ userId: 1, stage: 1, updatedAt: -1 });

export const ApplicationModel = model<IApplication>("Application", ApplicationSchema);
