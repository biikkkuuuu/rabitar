export interface FetchJsonOptions {
  timeoutMs?: number;
  retries?: number;
  backoffMs?: number;
  headers?: Record<string, string>;
}

export async function fetchJsonWithRetry<T>(
  url: string,
  options: FetchJsonOptions = {}
): Promise<T> {
  const timeoutMs = options.timeoutMs ?? 9_000;
  const retries = options.retries ?? 2;
  const backoffMs = options.backoffMs ?? 400;

  let lastError: unknown;

  for (let attempt = 0; attempt <= retries; attempt++) {
    try {
      const response = await fetch(url, {
        method: "GET",
        signal: AbortSignal.timeout(timeoutMs),
        headers: {
          Accept: "application/json",
          "User-Agent": "RabitarBackend/0.1 (+https://rabitar.app)",
          ...options.headers
        }
      });

      if (response.status === 429 || response.status >= 500) {
        throw new Error(`HTTP ${response.status} from ${url}`);
      }
      if (!response.ok) {
        // 4xx client errors (404, 400) should not be retried repeatedly
        const err = new Error(`Non-retryable HTTP ${response.status} from ${url}`);
        (err as { noRetry?: boolean }).noRetry = true;
        throw err;
      }

      return (await response.json()) as T;
    } catch (err) {
      lastError = err;
      if ((err as { noRetry?: boolean })?.noRetry || attempt === retries) {
        break;
      }
      const jitter = Math.floor(Math.random() * 150);
      await new Promise((resolve) =>
        setTimeout(resolve, backoffMs * Math.pow(2, attempt) + jitter)
      );
    }
  }

  throw lastError instanceof Error ? lastError : new Error(String(lastError));
}
