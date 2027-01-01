import dotenv from "dotenv";
import { z } from "zod";

dotenv.config();

const EnvSchema = z.object({
  PORT: z.coerce.number().int().min(1).max(65535).default(8000),
  NODE_ENV: z.enum(["development", "test", "production"]).default("development"),
  CORS_ORIGINS: z.string().default("*"),
  MONGODB_URI: z.string().min(1).default("mongodb://127.0.0.1:27017/rabitar"),
  JWT_SECRET: z
    .string()
    .min(16)
    .default("rabitar_dev_jwt_secret_change_in_production_2027"),
  JWT_EXPIRES_IN: z.string().default("30d"),
  GOOGLE_CLIENT_ID: z.string().optional().default(""),
  ENABLE_DEV_LOGIN: z
    .string()
    .optional()
    .transform((v) => v === "true"),
  R2_ACCOUNT_ID: z.string().optional().default(""),
  R2_ACCESS_KEY_ID: z.string().optional().default(""),
  R2_SECRET_ACCESS_KEY: z.string().optional().default(""),
  R2_BUCKET_NAME: z.string().default("rabitar-resumes"),
  R2_PUBLIC_BASE_URL: z.string().optional().default(""),
  GEMINI_API_KEY: z.string().optional().default(""),
  GEMINI_MODEL: z.string().default("gemini-2.5-flash"),
  HUNTER_API_KEY: z.string().optional().default(""),
  APOLLO_API_KEY: z.string().optional().default("")
});

const parsed = EnvSchema.safeParse(process.env);
if (!parsed.success) {
  console.error("Invalid environment variables:", parsed.error.flatten().fieldErrors);
  process.exit(1);
}

export const env = {
  ...parsed.data,
  isProduction: parsed.data.NODE_ENV === "production",
  allowDevLogin:
    parsed.data.NODE_ENV !== "production" &&
    (process.env.ENABLE_DEV_LOGIN === undefined ? true : parsed.data.ENABLE_DEV_LOGIN)
};
