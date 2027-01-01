import { env } from "../config/env.js";
import { callGeminiProvider, type ProviderAttemptResult } from "./geminiClient.js";

export type AiTaskType = "chat" | "structured" | "draft";
export type AiProviderName = "gemini" | "groq" | "openrouter";

export interface AiRouterRequest {
  task: AiTaskType;
  systemInstruction?: string;
  prompt: string;
  temperature?: number;
  maxTokens?: number;
  jsonMode?: boolean;
  timeoutMs?: number;
  validateJson?: (parsed: unknown) => boolean;
}

export interface AiRouterResponse {
  text: string;
  providerUsed: AiProviderName;
  attempts: Array<{ provider: AiProviderName; outcome: string }>;
}

const TASK_PROVIDER_CHAIN: Record<AiTaskType, readonly AiProviderName[]> = {
  chat: ["groq", "gemini", "openrouter"],
  structured: ["gemini", "groq", "openrouter"],
  draft: ["gemini", "groq", "openrouter"]
};

function stripJsonCodeFences(raw: string): string {
  return raw
    .trim()
    .replace(/^```(?:json)?\s*/i, "")
    .replace(/```\s*$/i, "")
    .trim();
}

function isProviderConfigured(provider: AiProviderName): boolean {
  switch (provider) {
    case "gemini":
      return Boolean(env.GEMINI_API_KEY.trim());
    case "groq":
      return Boolean(env.GROQ_API_KEY.trim());
    case "openrouter":
      return Boolean(env.OPENROUTER_API_KEY.trim());
  }
}

async function callOpenAiCompatibleProvider(params: {
  provider: "groq" | "openrouter";
  endpoint: string;
  apiKey: string;
  model: string;
  request: AiRouterRequest;
  extraHeaders?: Record<string, string>;
}): Promise<ProviderAttemptResult> {
  const maxTokens = Math.min(
    Math.max(params.request.maxTokens ?? 700, 64),
    env.AI_MAX_TOKENS_CAP
  );
  const timeoutMs = params.request.timeoutMs ?? env.AI_REQUEST_TIMEOUT_MS;

  const messages: Array<{ role: "system" | "user"; content: string }> = [];
  if (params.request.systemInstruction?.trim()) {
    messages.push({ role: "system", content: params.request.systemInstruction.trim() });
  }
  messages.push({ role: "user", content: params.request.prompt });

  const payload: Record<string, unknown> = {
    model: params.model,
    messages,
    temperature: params.request.temperature ?? 0.35,
    max_tokens: maxTokens,
    ...(params.request.jsonMode ? { response_format: { type: "json_object" } } : {})
  };

  try {
    const res = await fetch(params.endpoint, {
      method: "POST",
      signal: AbortSignal.timeout(timeoutMs),
      headers: {
        Authorization: `Bearer ${params.apiKey}`,
        "Content-Type": "application/json",
        ...params.extraHeaders
      },
      body: JSON.stringify(payload)
    });

    if (!res.ok) {
      return {
        ok: false,
        statusCode: res.status,
        errorReason: `http_${res.status}`
      };
    }

    const data = (await res.json()) as {
      choices?: Array<{ message?: { content?: string | null } }>;
    };
    const text = data.choices?.[0]?.message?.content?.trim();
    if (!text) {
      return { ok: false, statusCode: res.status, errorReason: "empty_response" };
    }

    return { ok: true, text, statusCode: res.status };
  } catch (err) {
    const msg = (err as Error)?.name === "TimeoutError" ? "timeout" : "network_error";
    return { ok: false, errorReason: msg };
  }
}

async function invokeProvider(
  provider: AiProviderName,
  request: AiRouterRequest
): Promise<ProviderAttemptResult> {
  switch (provider) {
    case "gemini":
      return callGeminiProvider({
        systemInstruction: request.systemInstruction,
        prompt: request.prompt,
        temperature: request.temperature,
        maxOutputTokens: request.maxTokens,
        jsonMode: request.jsonMode,
        timeoutMs: request.timeoutMs
      });

    case "groq":
      return callOpenAiCompatibleProvider({
        provider: "groq",
        endpoint: "https://api.groq.com/openai/v1/chat/completions",
        apiKey: env.GROQ_API_KEY.trim(),
        model: env.GROQ_MODEL,
        request
      });

    case "openrouter":
      return callOpenAiCompatibleProvider({
        provider: "openrouter",
        endpoint: "https://openrouter.ai/api/v1/chat/completions",
        apiKey: env.OPENROUTER_API_KEY.trim(),
        model: env.OPENROUTER_MODEL,
        request,
        extraHeaders: {
          "HTTP-Referer": "https://rabitar.app",
          "X-Title": "Rabitar"
        }
      });
  }
}

/**
 * Routes AI requests across Groq, Gemini, and OpenRouter based on task type
 * with automatic failover on HTTP 429, 5xx, timeout, or invalid JSON responses.
 * Returns null if no providers are configured or all configured providers fail.
 */
export async function generateAiResponse(
  request: AiRouterRequest
): Promise<AiRouterResponse | null> {
  const chain = TASK_PROVIDER_CHAIN[request.task];
  const configured = chain.filter(isProviderConfigured);
  if (configured.length === 0) {
    return null;
  }

  const attempts: Array<{ provider: AiProviderName; outcome: string }> = [];

  for (const provider of configured) {
    const startedAt = Date.now();
    const res = await invokeProvider(provider, request);
    const latencyMs = Date.now() - startedAt;

    if (!res.ok || !res.text) {
      const reason = res.errorReason || "failed";
      attempts.push({ provider, outcome: reason });
      console.warn(
        `[AI:Router] task=${request.task} provider=${provider} failed=${reason} latencyMs=${latencyMs}`
      );
      continue;
    }

    let finalText = res.text;
    if (request.jsonMode) {
      const stripped = stripJsonCodeFences(finalText);
      try {
        const parsed = JSON.parse(stripped) as unknown;
        if (request.validateJson && !request.validateJson(parsed)) {
          attempts.push({ provider, outcome: "schema_validation_failed" });
          console.warn(
            `[AI:Router] task=${request.task} provider=${provider} failed=schema_validation_failed latencyMs=${latencyMs}`
          );
          continue;
        }
        finalText = stripped;
      } catch {
        attempts.push({ provider, outcome: "invalid_json" });
        console.warn(
          `[AI:Router] task=${request.task} provider=${provider} failed=invalid_json latencyMs=${latencyMs}`
        );
        continue;
      }
    }

    attempts.push({ provider, outcome: "ok" });
    console.info(
      `[AI:Router] task=${request.task} provider=${provider} status=ok latencyMs=${latencyMs}`
    );
    return {
      text: finalText,
      providerUsed: provider,
      attempts
    };
  }

  console.warn(`[AI:Router] task=${request.task} all_providers_failed fallback=deterministic`);
  return null;
}
