import { AppError } from "../../shared/errors/app-error";
import { toPublicBookmark } from "../../shared/types/bookmark";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { insightsRepository } from "../insights/insights.repository";
import { bookmarksRepository } from "./bookmarks.repository";
import type { CreateBookmarkInput } from "./bookmarks.schema";

export const bookmarksService = {
  async list(userId: string, pagination: Pagination) {
    const { items, total } = await bookmarksRepository.list(userId, pagination);
    return paginated(items.map(toPublicBookmark), total, pagination);
  },

  /**
   * Idempotent: saving an already bookmarked insight returns the existing row
   * so a retry from the mobile client does not fail with a unique constraint.
   */
  async add(userId: string, input: CreateBookmarkInput) {
    const insight = await insightsRepository.findPublishedById(input.targetId);
    if (!insight) {
      throw new AppError(404, "NOT_FOUND", "Insight not found");
    }

    const existing = await bookmarksRepository.findByUserAndInsight(userId, input.targetId);
    if (existing) {
      return { bookmark: toPublicBookmark(existing), created: false };
    }

    const bookmark = await bookmarksRepository.create(userId, input.targetId);
    return { bookmark: toPublicBookmark(bookmark), created: true };
  },

  async remove(userId: string, bookmarkId: string) {
    const bookmark = await bookmarksRepository.findById(bookmarkId);
    // A bookmark owned by someone else is reported as missing, not forbidden,
    // so the endpoint does not reveal other users' bookmark ids.
    if (!bookmark || bookmark.userId !== userId) {
      throw new AppError(404, "NOT_FOUND", "Bookmark not found");
    }
    await bookmarksRepository.delete(bookmarkId);
  },
};
