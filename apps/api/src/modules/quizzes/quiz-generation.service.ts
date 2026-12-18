import { Prisma } from "@prisma/client";
import { getAiProvider } from "../../integrations/ai/ai-provider.factory";
import { AppError } from "../../shared/errors/app-error";
import { runAuditedGeneration } from "../content-generation/generation-audit";
import {
  buildQuizPrompt,
  parseGeneratedQuiz,
  QuizGenerationError,
  shuffleQuizOptions,
} from "./quiz-generation";
import { quizzesRepository } from "./quizzes.repository";

const QUIZ_PROMPT_VERSION = 1;

function isUniqueConstraintError(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2002";
}

export const quizGenerationService = {
  /**
   * Returns the stored quiz for an insight, generating it with the configured
   * AI provider the first time. Generation is lazy so existing insights get a
   * quiz without any manual seeding, and it is idempotent thanks to the
   * database constraints.
   */
  async ensureForInsight(insightId: string) {
    const existing = await quizzesRepository.findQuestionsByInsight(insightId);
    if (existing.length > 0) {
      return existing;
    }

    const insight = await quizzesRepository.findPublishedInsight(insightId);
    if (!insight) {
      throw new AppError(404, "NOT_FOUND", "Insight not found");
    }

    try {
      const provider = getAiProvider();
      const prompt = buildQuizPrompt(insight);

      const quiz = await runAuditedGeneration(
        {
          contentDate: insight.publishedAt,
          contentType: "QUIZ",
          referenceId: insightId,
          promptVersion: QUIZ_PROMPT_VERSION,
        },
        async () => {
          const raw = await provider.complete(
            [
              { role: "system", content: prompt.system },
              { role: "user", content: prompt.user },
            ],
            { temperature: 0.4, maxTokens: 8000 },
          );
          return shuffleQuizOptions(parseGeneratedQuiz(raw));
        },
      );

      return await quizzesRepository.createQuiz(insightId, quiz);
    } catch (error) {
      if (isUniqueConstraintError(error)) {
        const questions = await quizzesRepository.findQuestionsByInsight(insightId);
        if (questions.length > 0) {
          return questions;
        }
      }

      console.warn(
        `Quiz generation failed for insight ${insightId}:`,
        error instanceof QuizGenerationError || error instanceof Error ? error.message : error,
      );
      throw new AppError(
        503,
        "QUIZ_GENERATION_FAILED",
        "The quiz could not be generated right now. Please try again.",
      );
    }
  },
};
