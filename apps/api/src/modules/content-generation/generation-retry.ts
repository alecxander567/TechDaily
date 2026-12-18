const DEFAULT_ATTEMPTS = 2;
const BASE_DELAY_MS = 400;

/**
 * Runs an AI generation with a small, bounded number of attempts. Provider
 * hiccups and invalid output get one more try; the delay gives a rate-limited
 * provider a moment to recover. Never retries forever.
 */
export async function withBoundedRetry<T>(
  operation: () => Promise<T>,
  attempts: number = DEFAULT_ATTEMPTS,
): Promise<T> {
  let lastError: unknown;

  for (let attempt = 1; attempt <= attempts; attempt += 1) {
    try {
      return await operation();
    } catch (error) {
      lastError = error;
      if (attempt < attempts) {
        await new Promise((resolve) => setTimeout(resolve, BASE_DELAY_MS * attempt));
      }
    }
  }

  throw lastError;
}
