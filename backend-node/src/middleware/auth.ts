import type { NextFunction, Request, Response } from "express";
import jwt, { type SignOptions } from "jsonwebtoken";
import { env } from "../config/env.js";

export interface AuthPayload {
  userId: string;
  email: string;
}

export interface AuthenticatedRequest extends Request {
  authUser?: AuthPayload;
}

export function signUserToken(payload: AuthPayload): string {
  const options: SignOptions = {
    expiresIn: env.JWT_EXPIRES_IN as SignOptions["expiresIn"]
  };
  return jwt.sign(payload, env.JWT_SECRET, options);
}

export function requireAuth(
  req: AuthenticatedRequest,
  res: Response,
  next: NextFunction
): void {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    res.status(401).json({ error: "Authorization Bearer token is required" });
    return;
  }

  const token = authHeader.slice("Bearer ".length).trim();
  if (!token) {
    res.status(401).json({ error: "Empty Bearer token" });
    return;
  }

  try {
    const decoded = jwt.verify(token, env.JWT_SECRET) as jwt.JwtPayload;
    const userId = typeof decoded.userId === "string" ? decoded.userId : "";
    const email = typeof decoded.email === "string" ? decoded.email : "";
    if (!userId || !email) {
      res.status(401).json({ error: "Invalid token claims" });
      return;
    }
    req.authUser = { userId, email };
    next();
  } catch {
    res.status(401).json({ error: "Invalid or expired authentication token" });
  }
}
