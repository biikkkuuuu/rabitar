import path from "node:path";
import { Router } from "express";
import multer from "multer";
import { UserModel } from "../models/index.js";
import { requireAuth, type AuthenticatedRequest } from "../middleware/auth.js";
import { uploadLimiter } from "../middleware/rateLimiter.js";
import { parseResumeBuffer } from "../services/resumeParser.js";
import { storeResumeFile } from "../services/storage.js";

const router = Router();

const ALLOWED_EXTENSIONS = new Set([".pdf", ".docx", ".doc"]);
const ALLOWED_MIME_TYPES = new Set([
  "application/pdf",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  "application/msword",
  "application/octet-stream"
]);

const upload = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: 5 * 1024 * 1024
  },
  fileFilter: (_req, file, cb) => {
    const ext = path.extname(file.originalname).toLowerCase();
    if (!ALLOWED_EXTENSIONS.has(ext) && !ALLOWED_MIME_TYPES.has(file.mimetype)) {
      cb(new Error("Only PDF or DOCX/DOC resume files are allowed"));
      return;
    }
    cb(null, true);
  }
});

router.post(
  "/upload",
  requireAuth,
  uploadLimiter,
  upload.single("resume"),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const file = req.file;
      if (!file) {
        res.status(400).json({ error: "Resume file field 'resume' is required" });
        return;
      }

      const userId = req.authUser!.userId;
      const parsed = await parseResumeBuffer(file.buffer, file.originalname, file.mimetype);
      const stored = await storeResumeFile(
        userId,
        file.originalname,
        file.buffer,
        file.mimetype || "application/pdf"
      );

      const updatedUser = await UserModel.findByIdAndUpdate(
        userId,
        {
          $set: {
            resumeName: file.originalname,
            resumeUrl: stored.url,
            resumeStorageKey: stored.storageKey,
            resumeText: parsed.rawText,
            skills: parsed.skills,
            experience: parsed.experience,
            education: parsed.education,
            experienceEntries: parsed.experienceEntries,
            educationEntries: parsed.educationEntries,
            projects: parsed.projects
          }
        },
        { new: true }
      );

      if (!updatedUser) {
        res.status(404).json({ error: "User not found" });
        return;
      }

      res.status(201).json({
        resumeName: updatedUser.resumeName,
        resumeUrl: updatedUser.resumeUrl,
        storageKey: updatedUser.resumeStorageKey,
        storageProvider: stored.provider,
        extractionMode: parsed.extractionMode,
        skills: updatedUser.skills,
        experience: updatedUser.experienceEntries,
        education: updatedUser.educationEntries,
        projects: updatedUser.projects,
        experienceSummaries: updatedUser.experience,
        educationSummaries: updatedUser.education,
        textLength: parsed.textLength,
        parsedAt: new Date().toISOString()
      });
    } catch (err) {
      next(err);
    }
  }
);

export default router;
