import { Document, Schema, model } from "mongoose";

export interface IJob extends Document {
  canonicalKey: string;
  title: string;
  company: string;
  companySlug: string;
  location: string;
  region: "India" | "Global";
  workType: "Internships" | "Full time" | "Both";
  roles: string[];
  skills: string[];
  salaryText: string;
  description: string;
  sources: string[];
  sourceUrl: string;
  externalId: string;
  countryFormat: string;
  globalPerk: string;
  postedAt: Date;
  isActive: boolean;
  createdAt: Date;
  updatedAt: Date;
}

const JobSchema = new Schema<IJob>(
  {
    canonicalKey: { type: String, required: true, trim: true },
    title: { type: String, required: true, trim: true },
    company: { type: String, required: true, trim: true },
    companySlug: { type: String, trim: true, lowercase: true, default: "" },
    location: { type: String, required: true, trim: true },
    region: { type: String, enum: ["India", "Global"], default: "India" },
    workType: {
      type: String,
      enum: ["Internships", "Full time", "Both"],
      default: "Full time"
    },
    roles: { type: [String], default: [] },
    skills: { type: [String], default: [] },
    salaryText: { type: String, trim: true, default: "" },
    description: { type: String, default: "" },
    sources: { type: [String], default: [] },
    sourceUrl: { type: String, required: true, trim: true },
    externalId: { type: String, trim: true, default: "" },
    countryFormat: { type: String, trim: true, default: "India" },
    globalPerk: { type: String, trim: true, default: "" },
    postedAt: { type: Date, default: Date.now },
    isActive: { type: Boolean, default: true }
  },
  { timestamps: true, collection: "jobs" }
);

JobSchema.index({ canonicalKey: 1 }, { unique: true });
JobSchema.index({ sourceUrl: 1 }, { unique: true });
JobSchema.index({ isActive: 1, workType: 1, postedAt: -1 });
JobSchema.index({ roles: 1, isActive: 1 });
JobSchema.index({ region: 1, isActive: 1 });

export const JobModel = model<IJob>("Job", JobSchema);
