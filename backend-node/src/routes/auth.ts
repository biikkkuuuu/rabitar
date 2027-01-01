import { Router } from "express";
import { OAuth2Client } from "google-auth-library";
import { z } from "zod";
import { env } from "../config/env.js";
import { UserModel, type IUser } from "../models/index.js";
import { requireAuth, signUserToken, type AuthenticatedRequest } from "../middleware/auth.js";
import { authLimiter } from "../middleware/rateLimiter.js";
import { validateBody } from "../middleware/validate.js";
import { exchangeGmailAuthCode } from "../services/gmailService.js";

const router = Router();
const googleClient = new OAuth2Client(env.GOOGLE_CLIENT_ID || undefined);

const googleAuthSchema = z.object({
  idToken: z.string().min(10, "Google idToken is required")
});

const devLoginSchema = z.object({
  email: z.string().email("Valid email is required"),
  name: z.string().trim().min(1).max(120).optional()
});

function serializeAuthUser(user: IUser) {
  return {
    id: String(user._id),
    email: user.email,
    name: user.name,
    role: user.role,
    field: user.field,
    workType: user.workType,
    openCities: user.openCities,
    targetRoles: user.targetRoles,
    hasCompletedOrSkippedOnboarding: user.hasCompletedOrSkippedOnboarding
  };
}

router.post(
  "/google",
  authLimiter,
  validateBody(googleAuthSchema),
  async (req, res, next) => {
    try {
      const { idToken } = req.body as z.infer<typeof googleAuthSchema>;
      const ticket = await googleClient.verifyIdToken({
        idToken,
        audience: env.GOOGLE_CLIENT_ID || undefined
      });
      const payload = ticket.getPayload();
      if (!payload || !payload.email || !payload.sub) {
        res.status(401).json({ error: "Invalid Google ID token payload" });
        return;
      }

      const email = payload.email.toLowerCase();
      let user = await UserModel.findOne({
        $or: [{ googleId: payload.sub }, { email }]
      });

      if (!user) {
        user = await UserModel.create({
          email,
          googleId: payload.sub,
          name: payload.name ?? "",
          authProvider: "google"
        });
      } else {
        let dirty = false;
        if (!user.googleId) {
          user.googleId = payload.sub;
          dirty = true;
        }
        if (!user.name && payload.name) {
          user.name = payload.name;
          dirty = true;
        }
        if (dirty) await user.save();
      }

      const token = signUserToken({ userId: String(user._id), email: user.email });
      res.json({ token, user: serializeAuthUser(user) });
    } catch (err) {
      next(err);
    }
  }
);

router.post(
  "/dev-login",
  authLimiter,
  validateBody(devLoginSchema),
  async (req, res, next) => {
    try {
      if (!env.allowDevLogin) {
        res.status(403).json({ error: "Dev login is disabled in this environment" });
        return;
      }

      const { email, name } = req.body as z.infer<typeof devLoginSchema>;
      const normalizedEmail = email.toLowerCase();

      const user = await UserModel.findOneAndUpdate(
        { email: normalizedEmail },
        {
          $setOnInsert: {
            email: normalizedEmail,
            authProvider: "dev"
          },
          ...(name ? { $set: { name } } : {})
        },
        { upsert: true, new: true }
      );

      const token = signUserToken({ userId: String(user._id), email: user.email });
      res.json({ token, user: serializeAuthUser(user) });
    } catch (err) {
      next(err);
    }
  }
);

const gmailConnectSchema = z
  .object({
    authCode: z.string().trim().min(4).optional(),
    refreshToken: z.string().trim().min(10).optional(),
    gmailEmail: z.string().trim().email().optional()
  })
  .refine((v) => Boolean(v.authCode || v.refreshToken), {
    message: "Provide 'authCode' from Google OAuth (gmail.send scope)"
  });

router.post(
  "/gmail/connect",
  requireAuth,
  validateBody(gmailConnectSchema),
  async (req: AuthenticatedRequest, res, next) => {
    try {
      const body = req.body as z.infer<typeof gmailConnectSchema>;
      const userId = req.authUser!.userId;

      let refreshToken = "";
      if (body.authCode) {
        const exchanged = await exchangeGmailAuthCode(body.authCode);
        refreshToken = exchanged.refreshToken;
      } else if (body.refreshToken && !env.isProduction) {
        refreshToken = body.refreshToken;
      } else {
        res.status(400).json({ error: "authCode is required in production" });
        return;
      }

      const updated = await UserModel.findByIdAndUpdate(
        userId,
        {
          $set: {
            isGmailConnected: true,
            gmailRefreshToken: refreshToken,
            ...(body.gmailEmail ? { gmailEmail: body.gmailEmail.toLowerCase() } : {})
          }
        },
        { new: true }
      );
      if (!updated) {
        res.status(404).json({ error: "User not found" });
        return;
      }

      res.json({
        isGmailConnected: true,
        gmailEmail: updated.gmailEmail || updated.email
      });
    } catch (err) {
      next(err);
    }
  }
);

router.post("/gmail/disconnect", requireAuth, async (req: AuthenticatedRequest, res, next) => {
  try {
    await UserModel.findByIdAndUpdate(req.authUser!.userId, {
      $set: { isGmailConnected: false, gmailRefreshToken: "" }
    });
    res.json({ isGmailConnected: false });
  } catch (err) {
    next(err);
  }
});

export default router;
