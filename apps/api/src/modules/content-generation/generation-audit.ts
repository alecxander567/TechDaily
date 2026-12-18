import type { ContentType } from "@prisma/client";
import { env } from "../../config/env";
import { generationRunRepository } from "./generation-run.repository";
import { withBoundedRetry } from "./generation-retry";

export interface GenerationAuditInput {
  contentDate?: Date | null;
  contentType: ContentType;
  referenceId?: string | null;
  promptVersion: number;
}

/**
 * Runs one AI generation with bounded retries and records the outcome in
 * `content_generation_runs`. Errors are rethrown so each feature keeps its own
 * user-facing mapping (503, fallback, and so on).
 */
export async function runAuditedGeneration<T>(
  input: GenerationAuditInput,
  generate: () => Promise<T>,
): Promise<T> {
  const run = await generationRunRepository.start({
    contentDate: input.contentDate ?? null,
    contentType: input.contentType,
    referenceId: input.referenceId ?? null,
    provider: env.AI_PROVIDER,
    promptVersion: input.promptVersion,
  });

  try {
    const result = await withBoundedRetry(generate);
    await generationRunRepository.succeed(run.id);
    return result;
  } catch (error) {
    await generationRunRepository.fail(
      run.id,
      error instanceof Error ? error.message : String(error),
    );
    throw error;
  }
}
