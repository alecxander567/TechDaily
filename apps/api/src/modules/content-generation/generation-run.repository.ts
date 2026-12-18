import type { ContentType } from "@prisma/client";
import { prisma } from "../../database/prisma";

export interface GenerationRunStart {
  contentDate?: Date | null;
  contentType: ContentType;
  referenceId?: string | null;
  provider: string;
  promptVersion: number;
}

export const generationRunRepository = {
  start(input: GenerationRunStart) {
    return prisma.contentGenerationRun.create({
      data: {
        contentDate: input.contentDate ?? null,
        contentType: input.contentType,
        referenceId: input.referenceId ?? null,
        provider: input.provider,
        promptVersion: input.promptVersion,
        status: "STARTED",
      },
    });
  },

  succeed(runId: string) {
    return prisma.contentGenerationRun.update({
      where: { id: runId },
      data: { status: "SUCCEEDED", completedAt: new Date() },
    });
  },

  fail(runId: string, errorMessage: string) {
    return prisma.contentGenerationRun.update({
      where: { id: runId },
      data: {
        status: "FAILED",
        // Keep the audit row bounded even when a provider returns a huge error.
        errorMessage: errorMessage.slice(0, 2000),
        completedAt: new Date(),
      },
    });
  },
};
