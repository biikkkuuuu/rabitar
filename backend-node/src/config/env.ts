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
  GOOGLE_CLIENT_SECRET: z.string().optional().default(""),
  GOOGLE_OAUTH_REDIRECT_URI: z.string().optional().default(""),
  ENABLE_DEV_LOGIN: z
    .string()
    .optional()
    .transform((v) => v === "true"),
  R2_ACCOUNT_ID: z.string().optional().default(""),
  R2_ACCESS_KEY_ID: z.string().optional().default(""),
  R2_SECRET_ACCESS_KEY: z.string().optional().default(""),
  R2_BUCKET_NAME: z.string().default("rabitar-resumes"),
  R2_PUBLIC_URL: z.string().optional().default(""),
  R2_PUBLIC_BASE_URL: z.string().optional().default(""),
  GEMINI_API_KEY: z.string().optional().default(""),
  GEMINI_MODEL: z.string().default("gemini-2.5-flash"),
  GROQ_API_KEY: z.string().optional().default(""),
  GROQ_MODEL: z.string().default("llama-3.3-70b-versatile"),
  OPENROUTER_API_KEY: z.string().optional().default(""),
  OPENROUTER_MODEL: z.string().default("google/gemini-2.0-flash-001"),
  AI_REQUEST_TIMEOUT_MS: z.coerce.number().int().min(2000).max(60000).default(12000),
  AI_MAX_TOKENS_CAP: z.coerce.number().int().min(100).max(4096).default(1600),
  HUNTER_API_KEY: z.string().optional().default(""),
  APOLLO_API_KEY: z.string().optional().default(""),
  JSEARCH_API_KEY: z.string().optional().default(""),
  ADZUNA_APP_ID: z.string().optional().default(""),
  ADZUNA_APP_KEY: z.string().optional().default(""),
  WHATSAPP_TOKEN: z.string().optional().default(""),
  WHATSAPP_PHONE_NUMBER_ID: z.string().optional().default(""),
  WHATSAPP_VERIFY_TOKEN: z.string().optional().default(""),
  FCM_SERVER_KEY: z.string().optional().default("")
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

export interface IntegrationChecklist {
  environment: string;
  configuredKeys: string[];
  missingKeys: string[];
  capabilities: {
    realAiGemini: boolean;
    groqAi: boolean;
    openRouterAi: boolean;
    apolloContacts: boolean;
    hunterContacts: boolean;
    jsearchIndiaJobs: boolean;
    adzunaIndiaJobs: boolean;
    gmailSendOAuth: boolean;
    cloudflareR2: boolean;
    whatsappWebhook: boolean;
    fcmPush: boolean;
  };
}

export function getIntegrationChecklist(): IntegrationChecklist {
  const checks: Array<[string, boolean]> = [
    ["GEMINI_API_KEY", Boolean(env.GEMINI_API_KEY.trim())],
    ["GROQ_API_KEY", Boolean(env.GROQ_API_KEY.trim())],
    ["OPENROUTER_API_KEY", Boolean(env.OPENROUTER_API_KEY.trim())],
    ["APOLLO_API_KEY", Boolean(env.APOLLO_API_KEY.trim())],
    ["HUNTER_API_KEY", Boolean(env.HUNTER_API_KEY.trim())],
    ["JSEARCH_API_KEY", Boolean(env.JSEARCH_API_KEY.trim())],
    ["ADZUNA_APP_ID", Boolean(env.ADZUNA_APP_ID.trim())],
    ["ADZUNA_APP_KEY", Boolean(env.ADZUNA_APP_KEY.trim())],
    ["GOOGLE_CLIENT_ID", Boolean(env.GOOGLE_CLIENT_ID.trim())],
    ["GOOGLE_CLIENT_SECRET", Boolean(env.GOOGLE_CLIENT_SECRET.trim())],
    ["R2_ACCOUNT_ID", Boolean(env.R2_ACCOUNT_ID.trim())],
    ["R2_ACCESS_KEY_ID", Boolean(env.R2_ACCESS_KEY_ID.trim())],
    ["R2_SECRET_ACCESS_KEY", Boolean(env.R2_SECRET_ACCESS_KEY.trim())],
    ["WHATSAPP_TOKEN", Boolean(env.WHATSAPP_TOKEN.trim())],
    ["WHATSAPP_PHONE_NUMBER_ID", Boolean(env.WHATSAPP_PHONE_NUMBER_ID.trim())],
    ["WHATSAPP_VERIFY_TOKEN", Boolean(env.WHATSAPP_VERIFY_TOKEN.trim())],
    ["FCM_SERVER_KEY", Boolean(env.FCM_SERVER_KEY.trim())]
  ];

  const configuredKeys = checks.filter(([, ok]) => ok).map(([k]) => k);
  const missingKeys = checks.filter(([, ok]) => !ok).map(([k]) => k);

  return {
    environment: env.NODE_ENV,
    configuredKeys,
    missingKeys,
    capabilities: {
      realAiGemini: Boolean(env.GEMINI_API_KEY.trim()),
      groqAi: Boolean(env.GROQ_API_KEY.trim()),
      openRouterAi: Boolean(env.OPENROUTER_API_KEY.trim()),
      apolloContacts: Boolean(env.APOLLO_API_KEY.trim()),
      hunterContacts: Boolean(env.HUNTER_API_KEY.trim()),
      jsearchIndiaJobs: Boolean(env.JSEARCH_API_KEY.trim()),
      adzunaIndiaJobs: Boolean(env.ADZUNA_APP_ID.trim() && env.ADZUNA_APP_KEY.trim()),
      gmailSendOAuth: Boolean(env.GOOGLE_CLIENT_ID.trim() && env.GOOGLE_CLIENT_SECRET.trim()),
      cloudflareR2: Boolean(
        env.R2_ACCOUNT_ID.trim() &&
          env.R2_ACCESS_KEY_ID.trim() &&
          env.R2_SECRET_ACCESS_KEY.trim() &&
          env.R2_BUCKET_NAME.trim()
      ),
      whatsappWebhook: Boolean(
        env.WHATSAPP_TOKEN.trim() &&
          env.WHATSAPP_PHONE_NUMBER_ID.trim() &&
          env.WHATSAPP_VERIFY_TOKEN.trim()
      ),
      fcmPush: Boolean(env.FCM_SERVER_KEY.trim())
    }
  };
}
