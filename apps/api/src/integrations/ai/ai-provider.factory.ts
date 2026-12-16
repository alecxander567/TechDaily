import { env } from "../../config/env";
import type { AiProvider } from "./ai-provider";
import { OpenRouterProvider } from "./openrouter.client";

/**
 * Returns the configured AI provider. Throws when the provider is missing
 * credentials or is not integrated yet; callers map this to a 503 response.
 */
export function getAiProvider(): AiProvider {
  if (env.AI_PROVIDER === "openrouter") {
    if (!env.OPENROUTER_API_KEY) {
      throw new Error("OPENROUTER_API_KEY is not configured");
    }
    return new OpenRouterProvider(
      env.OPENROUTER_API_KEY,
      env.OPENROUTER_BASE_URL,
      env.OPENROUTER_MODEL,
    );
  }

  throw new Error(`AI provider "${env.AI_PROVIDER}" is not integrated yet`);
}
