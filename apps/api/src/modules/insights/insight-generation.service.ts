import { Prisma } from "@prisma/client";
import { getAiProvider } from "../../integrations/ai/ai-provider.factory";
import { AppError } from "../../shared/errors/app-error";
import { utcDateToCalendarDate } from "../../shared/utils/date";
import { INSIGHT_CATEGORIES } from "./insight-categories";
import {
  buildInsightPrompt,
  InsightGenerationError,
  parseGeneratedInsight,
} from "./insight-generation";
import { insightsRepository } from "./insights.repository";

/** One generated insight per content date, guarded by a unique source key. */
export function insightSourceKeyForDate(contentDate: Date): string {
  return `ai-daily:${utcDateToCalendarDate(contentDate)}`;
}

function isUniqueConstraintError(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2002";
}

export const insightGenerationService = {
  /**
   * Returns the AI-generated insight for a date, generating it once. Called
   * lazily when today's content has no published insight, so no manual
   * seeding is required.
   */
  async ensureForDate(contentDate: Date) {
    const sourceKey = insightSourceKeyForDate(contentDate);
    const existing = await insightsRepository.findBySourceKey(sourceKey);
    if (existing) {
      return existing;
    }

    const recent = await insightsRepository.listRecentTitles(10);

    try {
      const provider = getAiProvider();
      const prompt = buildInsightPrompt({
        contentDate: utcDateToCalendarDate(contentDate),
        recentTitles: recent.map((insight) => insight.title),
      });

      const raw = await provider.complete(
        [
          { role: "system", content: prompt.system },
          { role: "user", content: prompt.user },
        ],
        { temperature: 0.7, maxTokens: 5000 },
      );

      const draft = parseGeneratedInsight(raw);
      const labels = INSIGHT_CATEGORIES[draft.categorySlug];
      const category = await insightsRepository.upsertCategory(
        draft.categorySlug,
        labels.name,
        labels.description,
      );

      // Reading time is derived from the generated text, not trusted to the model.
      const estimatedReadMinutes = Math.min(
        5,
        Math.max(1, Math.ceil((draft.introduction.length + draft.body.length) / 900)),
      );

      return await insightsRepository.createGenerated({
        ...draft,
        categoryId: category.id,
        sourceKey,
        estimatedReadMinutes,
      });
    } catch (error) {
      if (isUniqueConstraintError(error)) {
        const insight = await insightsRepository.findBySourceKey(sourceKey);
        if (insight) {
          return insight;
        }
      }

      console.warn(
        `Insight generation failed for ${sourceKey}:`,
        error instanceof InsightGenerationError || error instanceof Error ? error.message : error,
      );
      throw new AppError(
        503,
        "INSIGHT_GENERATION_FAILED",
        "The daily insight could not be generated right now. Please try again.",
      );
    }
  },
};
