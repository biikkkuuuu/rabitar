import cors from "cors";
import express, { type NextFunction, type Request, type Response } from "express";
import helmet from "helmet";
import multer from "multer";
import { getDatabaseStatus } from "./config/database.js";
import { env, getIntegrationChecklist } from "./config/env.js";
import { apiLimiter } from "./middleware/rateLimiter.js";
import aiRouter from "./routes/ai.js";
import applicationsRouter from "./routes/applications.js";
import authRouter from "./routes/auth.js";
import jobsRouter from "./routes/jobs.js";
import profileRouter from "./routes/profile.js";
import { outreachRouter, referralsRouter } from "./routes/referrals.js";
import resumesRouter from "./routes/resumes.js";
import webhooksRouter from "./routes/webhooks.js";

export function createApp() {
  const app = express();

  app.set("trust proxy", 1);
  app.use(helmet());

  const allowedOrigins = env.CORS_ORIGINS.split(",").map((o) => o.trim()).filter(Boolean);
  app.use(
    cors({
      origin: allowedOrigins.includes("*") ? true : allowedOrigins,
      credentials: true
    })
  );

  app.use(express.json({ limit: "2mb" }));
  app.use((req, _res, next) => {
    const override = req.header("x-http-method-override")?.toUpperCase();
    if (req.method === "POST" && override === "PATCH") {
      req.method = "PATCH";
    }
    next();
  });
  app.use("/api", apiLimiter);

  app.get("/health", (_req, res) => {
    const dbStatus = getDatabaseStatus();
    res.json({
      status: dbStatus === "connected" ? "ok" : "degraded",
      database: dbStatus,
      version: "0.2.0",
      integrations: getIntegrationChecklist()
    });
  });

  app.use("/api/v1/auth", authRouter);
  app.use("/api/v1/ai", aiRouter);
  app.use("/api/v1/applications", applicationsRouter);
  app.use("/api/v1/jobs", jobsRouter);
  app.use("/api/v1/outreach", outreachRouter);
  app.use("/api/v1/profile", profileRouter);
  app.use("/api/v1/referrals", referralsRouter);
  app.use("/api/v1/resumes", resumesRouter);
  app.use("/api/v1/webhooks", webhooksRouter);

  app.use((_req, res) => {
    res.status(404).json({ error: "Endpoint not found" });
  });

  app.use((err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    if (err instanceof multer.MulterError) {
      res.status(400).json({ error: err.message });
      return;
    }

    if (err instanceof Error && err.message.includes("Only PDF or DOCX/DOC")) {
      res.status(400).json({ error: err.message });
      return;
    }

    const mongoErr = err as { code?: number };
    if (mongoErr?.code === 11000) {
      res.status(409).json({ error: "Duplicate resource conflict" });
      return;
    }

    console.error("Unhandled backend error:", err);
    res.status(500).json({
      error: env.isProduction ? "Internal server error" : (err as Error).message || "Internal server error"
    });
  });

  return app;
}
