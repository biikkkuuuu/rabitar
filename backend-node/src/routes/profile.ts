import { Router } from "express";
import { z } from "zod";
import { UserModel, type IUser } from "../models/index.js";
import { requireAuth, type AuthenticatedRequest } from "../middleware/auth.js";
import { validateBody } from "../middleware/validate.js";

const router = Router();

const updateProfileSchema = z.object({
  name: z.string().trim().max(160).optional(),
  role: z.string().trim().max(160).optional(),
  phone: z.string().trim().max(64).optional(),
  location: z.string().trim().max(160).optional(),
  email: z.string().trim().email().max(160).optional(),
  workType: z.enum(["Internships", "Full time", "Both", ""]).optional(),
  field: z.string().trim().max(160).optional(),
  preferredLocation: z.string().trim().max(240).optional(),
  openCities: z.array(z.string().trim().max(80)).max(20).optional(),
  targetRoles: z.array(z.string().trim().max(80)).max(20).optional(),
  stage: z.string().trim().max(80).optional(),
  preferredCvFormat: z.string().trim().max(40).optional(),
  resumeName: z.string().trim().max(240).optional(),
  skills: z.array(z.string().trim().max(60)).max(60).optional(),
  experience: z.array(z.string().trim().max(500)).max(30).optional(),
  education: z.array(z.string().trim().max(500)).max(20).optional(),
  gender: z.string().trim().max(40).optional(),
  dateOfBirth: z.string().trim().max(40).optional(),
  expectedAnnualPay: z.string().trim().max(80).optional(),
  expectedPay: z.string().trim().max(80).optional(),
  expectedMonthlyStipend: z.string().trim().max(80).optional(),
  stipend: z.string().trim().max(80).optional(),
  openToRelocate: z.string().trim().max(20).optional(),
  college: z.string().trim().max(160).optional(),
  availabilityStatus: z.string().trim().max(80).optional(),
  isRecruiterVisible: z.boolean().optional(),
  showResumeToRecruiters: z.boolean().optional(),
  notifyNewJobs: z.boolean().optional(),
  notifyAppUpdates: z.boolean().optional(),
  notifyWeeklySummary: z.boolean().optional(),
  isWhatsAppConnected: z.boolean().optional(),
  fcmToken: z.string().trim().max(512).optional(),
  hasCompletedOrSkippedOnboarding: z.boolean().optional()
});

function serializeProfile(user: IUser) {
  return {
    id: String(user._id),
    name: user.name,
    role: user.role,
    phone: user.phone,
    location: user.location,
    email: user.email,
    workType: user.workType,
    field: user.field,
    preferredLocation: user.preferredLocation,
    openCities: user.openCities,
    targetRoles: user.targetRoles,
    stage: user.stage,
    preferredCvFormat: user.preferredCvFormat,
    resumeName: user.resumeName,
    resumeUrl: user.resumeUrl,
    skills: user.skills,
    experience: user.experience,
    education: user.education,
    gender: user.gender,
    dateOfBirth: user.dateOfBirth,
    expectedAnnualPay: user.expectedAnnualPay,
    expectedMonthlyStipend: user.expectedMonthlyStipend,
    openToRelocate: user.openToRelocate,
    college: user.college,
    availabilityStatus: user.availabilityStatus,
    isRecruiterVisible: user.isRecruiterVisible,
    showResumeToRecruiters: user.showResumeToRecruiters,
    notifyNewJobs: user.notifyNewJobs,
    notifyAppUpdates: user.notifyAppUpdates,
    notifyWeeklySummary: user.notifyWeeklySummary,
    isWhatsAppConnected: user.isWhatsAppConnected,
    isGmailConnected: user.isGmailConnected,
    hasFcmToken: Boolean(user.fcmToken),
    hasCompletedOrSkippedOnboarding: user.hasCompletedOrSkippedOnboarding
  };
}

router.get("/", requireAuth, async (req: AuthenticatedRequest, res, next) => {
  try {
    const user = await UserModel.findById(req.authUser!.userId);
    if (!user) {
      res.status(404).json({ error: "User profile not found" });
      return;
    }
    res.json(serializeProfile(user));
  } catch (err) {
    next(err);
  }
});

router.put(
  "/",
  requireAuth,
  validateBody(updateProfileSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const body = req.body as z.infer<typeof updateProfileSchema>;
      const updates: Record<string, unknown> = {};

      if (body.name !== undefined) updates.name = body.name;
      if (body.role !== undefined) updates.role = body.role;
      if (body.phone !== undefined) updates.phone = body.phone;
      if (body.location !== undefined) updates.location = body.location;
      if (body.email !== undefined) updates.email = body.email.toLowerCase();
      if (body.workType !== undefined) updates.workType = body.workType;
      if (body.field !== undefined) updates.field = body.field;
      if (body.preferredLocation !== undefined) updates.preferredLocation = body.preferredLocation;
      if (body.openCities !== undefined) {
        updates.openCities = body.openCities;
        if (body.preferredLocation === undefined) {
          updates.preferredLocation = body.openCities.join(", ");
        }
      }
      if (body.targetRoles !== undefined) {
        updates.targetRoles = body.targetRoles;
        if (body.field === undefined && body.targetRoles.length > 0) {
          updates.field = body.targetRoles[0];
        }
      }
      if (body.stage !== undefined) updates.stage = body.stage;
      if (body.preferredCvFormat !== undefined) updates.preferredCvFormat = body.preferredCvFormat;
      if (body.resumeName !== undefined) updates.resumeName = body.resumeName;
      if (body.skills !== undefined) updates.skills = body.skills;
      if (body.experience !== undefined) updates.experience = body.experience;
      if (body.education !== undefined) updates.education = body.education;
      if (body.gender !== undefined) updates.gender = body.gender;
      if (body.dateOfBirth !== undefined) updates.dateOfBirth = body.dateOfBirth;

      const resolvedPay = body.expectedAnnualPay ?? body.expectedPay;
      if (resolvedPay !== undefined) updates.expectedAnnualPay = resolvedPay;

      const resolvedStipend = body.expectedMonthlyStipend ?? body.stipend;
      if (resolvedStipend !== undefined) updates.expectedMonthlyStipend = resolvedStipend;

      if (body.openToRelocate !== undefined) updates.openToRelocate = body.openToRelocate;
      if (body.college !== undefined) updates.college = body.college;
      if (body.availabilityStatus !== undefined) updates.availabilityStatus = body.availabilityStatus;
      if (body.isRecruiterVisible !== undefined) updates.isRecruiterVisible = body.isRecruiterVisible;
      if (body.showResumeToRecruiters !== undefined) {
        updates.showResumeToRecruiters = body.showResumeToRecruiters;
      }
      if (body.notifyNewJobs !== undefined) updates.notifyNewJobs = body.notifyNewJobs;
      if (body.notifyAppUpdates !== undefined) updates.notifyAppUpdates = body.notifyAppUpdates;
      if (body.notifyWeeklySummary !== undefined) updates.notifyWeeklySummary = body.notifyWeeklySummary;
      if (body.isWhatsAppConnected !== undefined) {
        updates.isWhatsAppConnected = body.isWhatsAppConnected;
      }
      if (body.fcmToken !== undefined) {
        updates.fcmToken = body.fcmToken;
      }
      if (body.hasCompletedOrSkippedOnboarding !== undefined) {
        updates.hasCompletedOrSkippedOnboarding = body.hasCompletedOrSkippedOnboarding;
      }

      const updated = await UserModel.findByIdAndUpdate(
        req.authUser!.userId,
        { $set: updates },
        { new: true, runValidators: true }
      );

      if (!updated) {
        res.status(404).json({ error: "User profile not found" });
        return;
      }

      res.json(serializeProfile(updated));
    } catch (err) {
      next(err);
    }
  }
);

export default router;
