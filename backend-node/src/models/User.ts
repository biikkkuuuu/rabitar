import { Document, Schema, model } from "mongoose";

export interface IResumeExperienceEntry {
  company: string;
  role: string;
  duration: string;
  highlights: string[];
}

export interface IResumeEducationEntry {
  degree: string;
  institution: string;
  year: string;
  grade: string;
}

export interface IResumeProjectEntry {
  name: string;
  techStack: string[];
  summary: string;
}

export interface IUser extends Document {
  email: string;
  googleId?: string;
  phone: string;
  name: string;
  authProvider: "google" | "whatsapp" | "email" | "dev";
  role: string;
  location: string;
  workType: "Internships" | "Full time" | "Both" | "";
  field: string;
  preferredLocation: string;
  openCities: string[];
  targetRoles: string[];
  stage: string;
  preferredCvFormat: string;
  resumeName: string;
  resumeUrl: string;
  resumeStorageKey: string;
  resumeText: string;
  skills: string[];
  experience: string[];
  education: string[];
  experienceEntries: IResumeExperienceEntry[];
  educationEntries: IResumeEducationEntry[];
  projects: IResumeProjectEntry[];
  gender: string;
  dateOfBirth: string;
  expectedAnnualPay: string;
  expectedMonthlyStipend: string;
  openToRelocate: string;
  college: string;
  availabilityStatus: string;
  isRecruiterVisible: boolean;
  showResumeToRecruiters: boolean;
  notifyNewJobs: boolean;
  notifyAppUpdates: boolean;
  notifyWeeklySummary: boolean;
  isWhatsAppConnected: boolean;
  isGmailConnected: boolean;
  gmailEmail: string;
  gmailRefreshToken: string;
  fcmToken: string;
  hasCompletedOrSkippedOnboarding: boolean;
  createdAt: Date;
  updatedAt: Date;
}

const UserSchema = new Schema<IUser>(
  {
    email: { type: String, required: true, trim: true, lowercase: true },
    googleId: { type: String, trim: true, default: undefined },
    phone: { type: String, trim: true, default: "" },
    name: { type: String, trim: true, default: "" },
    authProvider: {
      type: String,
      enum: ["google", "whatsapp", "email", "dev"],
      default: "email"
    },
    role: { type: String, trim: true, default: "" },
    location: { type: String, trim: true, default: "" },
    workType: {
      type: String,
      enum: ["Internships", "Full time", "Both", ""],
      default: "Both"
    },
    field: { type: String, trim: true, default: "" },
    preferredLocation: { type: String, trim: true, default: "" },
    openCities: { type: [String], default: [] },
    targetRoles: { type: [String], default: [] },
    stage: { type: String, trim: true, default: "Fresher" },
    preferredCvFormat: { type: String, trim: true, default: "India" },
    resumeName: { type: String, trim: true, default: "" },
    resumeUrl: { type: String, trim: true, default: "" },
    resumeStorageKey: { type: String, trim: true, default: "" },
    resumeText: { type: String, default: "" },
    skills: { type: [String], default: [] },
    experience: { type: [String], default: [] },
    education: { type: [String], default: [] },
    experienceEntries: {
      type: [
        {
          _id: false,
          company: { type: String, trim: true, default: "" },
          role: { type: String, trim: true, default: "" },
          duration: { type: String, trim: true, default: "" },
          highlights: { type: [String], default: [] }
        }
      ],
      default: []
    },
    educationEntries: {
      type: [
        {
          _id: false,
          degree: { type: String, trim: true, default: "" },
          institution: { type: String, trim: true, default: "" },
          year: { type: String, trim: true, default: "" },
          grade: { type: String, trim: true, default: "" }
        }
      ],
      default: []
    },
    projects: {
      type: [
        {
          _id: false,
          name: { type: String, trim: true, default: "" },
          techStack: { type: [String], default: [] },
          summary: { type: String, trim: true, default: "" }
        }
      ],
      default: []
    },
    gender: { type: String, trim: true, default: "" },
    dateOfBirth: { type: String, trim: true, default: "" },
    expectedAnnualPay: { type: String, trim: true, default: "" },
    expectedMonthlyStipend: { type: String, trim: true, default: "" },
    openToRelocate: { type: String, trim: true, default: "" },
    college: { type: String, trim: true, default: "" },
    availabilityStatus: { type: String, trim: true, default: "Actively looking" },
    isRecruiterVisible: { type: Boolean, default: true },
    showResumeToRecruiters: { type: Boolean, default: true },
    notifyNewJobs: { type: Boolean, default: true },
    notifyAppUpdates: { type: Boolean, default: true },
    notifyWeeklySummary: { type: Boolean, default: false },
    isWhatsAppConnected: { type: Boolean, default: false },
    isGmailConnected: { type: Boolean, default: false },
    gmailEmail: { type: String, trim: true, lowercase: true, default: "" },
    gmailRefreshToken: { type: String, default: "" },
    fcmToken: { type: String, trim: true, default: "" },
    hasCompletedOrSkippedOnboarding: { type: Boolean, default: false }
  },
  { timestamps: true, collection: "users" }
);

UserSchema.index({ email: 1 }, { unique: true });
UserSchema.index({ googleId: 1 }, { unique: true, sparse: true });
UserSchema.index({ isRecruiterVisible: 1, targetRoles: 1 });

export const UserModel = model<IUser>("User", UserSchema);
