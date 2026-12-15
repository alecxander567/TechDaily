import { env } from "../../config/env";
import { githubClient } from "../../integrations/github/github.client";
import type { InsightSummaryPayload } from "../../shared/types/insight";
import { utcDateToCalendarDate } from "../../shared/utils/date";
import { buildInsightDraft, CATEGORY_LABELS } from "./insight-builder";
import { insightsRepository } from "./insights.repository";

/** One generated insight per content date, guarded by a unique source key. */
export function sourceKeyForDate(contentDate: Date): string {
  return `github-daily:${utcDateToCalendarDate(contentDate)}`;
}

export const insightGenerationService = {
  /**
   * Returns the GitHub-sourced insight for the date, generating it once.
   * Requires GITHUB_TOKEN; without it the daily insight stays empty.
   */
  async ensureForDate(contentDate: Date): Promise<InsightSummaryPayload | null> {
    if (!env.GITHUB_TOKEN) {
      return null;
    }

    const sourceKey = sourceKeyForDate(contentDate);
    const existing = await insightsRepository.findBySourceKey(sourceKey);
    if (existing) {
      return existing;
    }

    const source = await githubClient.fetchDailyRepository(contentDate);
    if (!source) {
      return null;
    }

    const draft = buildInsightDraft(source.repository, source.readme);
    const labels = CATEGORY_LABELS[draft.categorySlug] ?? {
      name: draft.categorySlug,
      description: null,
    };
    const category = await insightsRepository.upsertCategory(
      draft.categorySlug,
      labels.name,
      labels.description,
    );

    return insightsRepository.createGenerated({
      ...draft,
      categoryId: category.id,
      sourceKey,
    });
  },
};
