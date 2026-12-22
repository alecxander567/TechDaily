import { Prisma } from "@prisma/client";
import { getAiProvider } from "../../integrations/ai/ai-provider.factory";
import { AppError } from "../../shared/errors/app-error";
import { utcDateToCalendarDate } from "../../shared/utils/date";
import { isDuplicateTitle } from "../../shared/utils/text";
import { runAuditedGeneration } from "../content-generation/generation-audit";
import { INSIGHT_CATEGORIES } from "./insight-categories";
import {
  buildInsightPrompt,
  InsightGenerationError,
  parseGeneratedInsight,
} from "./insight-generation";
import { insightsRepository } from "./insights.repository";

const INSIGHT_PROMPT_VERSION = 1;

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

    const recent = await insightsRepository.listRecentCoverage(10);
    const recentTitles = recent.map((insight) => insight.title);
    const recentCategories = recent.map((insight) => insight.category.slug);

    try {
      const provider = getAiProvider();
      const prompt = buildInsightPrompt({
        contentDate: utcDateToCalendarDate(contentDate),
        recentTitles,
        recentCategories,
      });

      const draft = await runAuditedGeneration(
        { contentDate, contentType: "INSIGHT", promptVersion: INSIGHT_PROMPT_VERSION },
        async () => {
          const raw = await provider.complete(
            [
              { role: "system", content: prompt.system },
              { role: "user", content: prompt.user },
            ],
            { temperature: 0.7, maxTokens: 5000 },
          );

          const parsed = parseGeneratedInsight(raw);
          if (isDuplicateTitle(parsed.title, recentTitles)) {
            throw new InsightGenerationError("AI returned a duplicate insight title");
          }
          return parsed;
        },
      );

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
