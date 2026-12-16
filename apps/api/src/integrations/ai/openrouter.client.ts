import type { AiCompletionOptions, AiMessage, AiProvider } from "./ai-provider";

const REQUEST_TIMEOUT_MS = 60_000;

interface OpenRouterChoice {
  finish_reason?: string;
  message?: { content?: string | null };
}

interface OpenRouterResponse {
  choices?: OpenRouterChoice[];
  error?: { message?: string };
}

/**
 * OpenRouter adapter using its OpenAI-compatible chat completions API.
 * Keeping the vendor call here means the quiz generator only sees AiProvider.
 */
export class OpenRouterProvider implements AiProvider {
  readonly name = "openrouter";

  constructor(
    private readonly apiKey: string,
    private readonly baseUrl: string,
    private readonly model: string,
  ) {}

  async complete(messages: AiMessage[], options: AiCompletionOptions = {}): Promise<string> {
    const endpoint = new URL(
      "chat/completions",
      this.baseUrl.endsWith("/") ? this.baseUrl : `${this.baseUrl}/`,
    );

    const response = await fetch(endpoint, {
      method: "POST",
      signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
      headers: {
        Authorization: `Bearer ${this.apiKey}`,
        "Content-Type": "application/json",
        "X-Title": "TechDaily",
      },
      body: JSON.stringify({
        model: this.model,
        messages,
        temperature: options.temperature ?? 0.4,
        ...(options.maxTokens ? { max_tokens: options.maxTokens } : {}),
      }),
    });

    if (!response.ok) {
      throw new Error(`OpenRouter request failed with status ${response.status}`);
    }

    const data = (await response.json()) as OpenRouterResponse;
    const choice = data.choices?.[0];
    const content = choice?.message?.content;
    if (!content || !content.trim()) {
      if (choice?.finish_reason === "length") {
        throw new Error("OpenRouter response hit the token limit before producing content");
      }
      throw new Error(data.error?.message ?? "OpenRouter returned an empty response");
    }
    return content;
  }
}
