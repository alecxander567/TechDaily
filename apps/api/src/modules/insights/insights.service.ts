import { env } from "../../config/env";
import { AppError } from "../../shared/errors/app-error";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { toCategoryWithCount, toInsightDetail, toInsightSummary } from "../../shared/types/insight";
import { dailyContentPublisher } from "../daily-content/daily-content.publisher";
import { insightGenerationService } from "./insight-generation.service";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { bookmarksRepository } from "../bookmarks/bookmarks.repository";
import { quizzesRepository } from "../quizzes/quizzes.repository";
import { insightsRepository } from "./insights.repository";

async function requirePublishedInsight(insightId: string) {
  const insight = await insightsRepository.findPublishedById(insightId);
  if (!insight) {
    throw new AppError(404, "NOT_FOUND", "Insight not found");
  }
  return insight;
}

export const insightsService = {
  async list(userId: string, pagination: Pagination, categorySlug?: string) {
    const { items, total } = await insightsRepository.listPublished(
      pagination,
      categorySlug,
      userId,
    );
    return paginated(
      items.map((item) => ({
        ...toInsightSummary(item),
        quizCompleted: item.quizAttempts.length > 0,
      })),
      total,
      pagination,
    );
  },

  async getDetail(insightId: string, userId: string) {
    const insight = await requirePublishedInsight(insightId);
    const [bookmark, quizCompleted] = await Promise.all([
      bookmarksRepository.findByUserAndInsight(userId, insightId),
      quizzesRepository.hasSubmittedAttempt(userId, insightId),
    ]);
    return {
      ...toInsightDetail(insight),
      isBookmarked: bookmark !== null,
      bookmarkId: bookmark?.id ?? null,
      quizCompleted,
    };
  },

  async listCategories() {
    const categories = await insightsRepository.listCategoriesWithPublishedCount();
    return categories.map(toCategoryWithCount);
  },

  /** Generates today's insight on demand (idempotent per date). */
  async generateToday() {
    const contentDate = calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE));
    const insight = await insightGenerationService.ensureForDate(contentDate);
    await dailyContentPublisher.linkIfComplete(contentDate);
    return toInsightDetail(insight);
  },
};
