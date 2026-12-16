export type AiRole = "system" | "user";

export interface AiMessage {
  role: AiRole;
  content: string;
}

export interface AiCompletionOptions {
  temperature?: number;
  maxTokens?: number;
}

/**
 * Provider-neutral contract for AI text generation. Feature code depends on
 * this interface so switching vendors never touches business logic.
 */
export interface AiProvider {
  readonly name: string;
  complete(messages: AiMessage[], options?: AiCompletionOptions): Promise<string>;
}
