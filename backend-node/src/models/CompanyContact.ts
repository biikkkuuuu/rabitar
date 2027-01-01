import { Document, Schema, model } from "mongoose";

export interface IDiscoveredContact {
  name: string;
  title: string;
  email: string;
  linkedinUrl: string;
  persona: "Recruiter" | "Hiring Manager" | "Peer";
  source: "apollo" | "hunter" | "pattern_fallback";
  verificationStatus: "verified" | "pattern_mx_valid" | "unverified";
  confidence: "High" | "Medium" | "Low";
}

export interface ICompanyContact extends Document {
  companyDomain: string;
  companyName: string;
  mxValid: boolean;
  emailPattern: string;
  contacts: IDiscoveredContact[];
  fetchedAt: Date;
}

const DiscoveredContactSchema = new Schema<IDiscoveredContact>(
  {
    name: { type: String, required: true, trim: true },
    title: { type: String, trim: true, default: "" },
    email: { type: String, trim: true, lowercase: true, default: "" },
    linkedinUrl: { type: String, trim: true, default: "" },
    persona: {
      type: String,
      enum: ["Recruiter", "Hiring Manager", "Peer"],
      default: "Recruiter"
    },
    source: {
      type: String,
      enum: ["apollo", "hunter", "pattern_fallback"],
      default: "pattern_fallback"
    },
    verificationStatus: {
      type: String,
      enum: ["verified", "pattern_mx_valid", "unverified"],
      default: "unverified"
    },
    confidence: {
      type: String,
      enum: ["High", "Medium", "Low"],
      default: "Medium"
    }
  },
  { _id: false }
);

const CompanyContactSchema = new Schema<ICompanyContact>(
  {
    companyDomain: { type: String, required: true, trim: true, lowercase: true },
    companyName: { type: String, required: true, trim: true },
    mxValid: { type: Boolean, default: false },
    emailPattern: { type: String, trim: true, default: "" },
    contacts: { type: [DiscoveredContactSchema], default: [] },
    fetchedAt: { type: Date, default: Date.now }
  },
  { collection: "company_contacts" }
);

CompanyContactSchema.index({ companyDomain: 1 }, { unique: true });
// 30-day TTL index so contact cache refreshes automatically every 30 days
CompanyContactSchema.index({ fetchedAt: 1 }, { expireAfterSeconds: 60 * 60 * 24 * 30 });

export const CompanyContactModel = model<ICompanyContact>(
  "CompanyContact",
  CompanyContactSchema
);
