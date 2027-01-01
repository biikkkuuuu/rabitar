import { env } from "../config/env.js";

export interface GeminiGenerateOptions {
  systemInstruction?: string;
  prompt: string;
  temperature?: number;
  maxOutputTokens?: number;
  jsonMode?: boolean;
  timeoutMs?: number;
}

export interface ProviderAttemptResult {
  ok: boolean;
  text?: string;
  statusCode?: number;
  errorReason?: string;
}

export async function callGeminiProvider(
  options: GeminiGenerateOptions
): Promise<ProviderAttemptResult> {
  const apiKey = env.GEMINI_API_KEY.trim();
  if (!apiKey) {
    return { ok: false, errorReason: "missing_api_key" };
  }

  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
    env.GEMINI_MODEL
  )}:generateContent?key=${encodeURIComponent(apiKey)}`;

  const maxTokens = Math.min(
    Math.max(options.maxOutputTokens ?? 700, 64),
    env.AI_MAX_TOKENS_CAP
  );
  const timeoutMs = options.timeoutMs ?? env.AI_REQUEST_TIMEOUT_MS;

  const body: Record<string, unknown> = {
    contents: [
      {
        role: "user",
        parts: [{ text: options.prompt }]
      }
    ],
    generationConfig: {
      temperature: options.temperature ?? 0.4,
      maxOutputTokens: maxTokens,
      ...(options.jsonMode ? { responseMimeType: "application/json" } : {})
    }
  };

  if (options.systemInstruction) {
    body.systemInstruction = {
      parts: [{ text: options.systemInstruction }]
    };
  }

  try {
    const res = await fetch(endpoint, {
      method: "POST",
      signal: AbortSignal.timeout(timeoutMs),
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });

    if (!res.ok) {
      return {
        ok: false,
        statusCode: res.status,
        errorReason: `http_${res.status}`
      };
    }

    const data = (await res.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const text = data.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    if (!text) {
      return { ok: false, statusCode: res.status, errorReason: "empty_response" };
    }

    return { ok: true, text, statusCode: res.status };
  } catch (err) {
    const msg = (err as Error)?.name === "TimeoutError" ? "timeout" : "network_error";
    return { ok: false, errorReason: msg };
  }
}

export async function generateGeminiText(
  options: GeminiGenerateOptions
): Promise<string | null> {
  const res = await callGeminiProvider(options);
  return res.ok ? (res.text ?? null) : null;
}
