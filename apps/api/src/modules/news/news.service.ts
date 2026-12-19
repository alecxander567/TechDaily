import { env } from "../../config/env";
import { hackerNewsClient } from "../../integrations/hacker-news/hacker-news.client";
import { AppError } from "../../shared/errors/app-error";
import { toPublicNewsItem } from "../../shared/types/news";
import { calendarDateToUtc, dateInTimeZone, utcDateToCalendarDate } from "../../shared/utils/date";
import { newsRepository } from "./news.repository";

const DAILY_STORY_LIMIT = 10;

export const newsService = {
  /**
   * Returns the cached snapshot for a content date, fetching it once when it is
   * missing. The scheduled worker pre-warms the same rows so the first user of
   * the day does not wait for the upstream APIs.
   */
  async ensureForDate(contentDate: Date) {
    const cached = await newsRepository.findByDate(contentDate);
    if (cached.length > 0) {
      return cached;
    }

    const stories = await hackerNewsClient.fetchDailyStories(DAILY_STORY_LIMIT);
    if (stories.length > 0) {
      await newsRepository.saveForDate(contentDate, stories);
    }
    return newsRepository.findByDate(contentDate);
  },

  /**
   * Read-through daily snapshot: the Hacker News APIs are queried once per
   * content date and the result is served from the database afterwards.
   */
  async today() {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const contentDate = calendarDateToUtc(date);

    try {
      const items = await this.ensureForDate(contentDate);
      return { date, timezonePolicy: env.CONTENT_TIMEZONE, items: items.map(toPublicNewsItem) };
    } catch {
      throw new AppError(502, "NEWS_UNAVAILABLE", "Tech news is temporarily unavailable");
    }
  },

  /** Best-effort pre-warm used by the worker; failures never block daily content. */
  async prewarmForDate(contentDate: Date): Promise<"cached" | "fetched" | "failed"> {
    try {
      const before = await newsRepository.findByDate(contentDate);
      await this.ensureForDate(contentDate);
      return before.length > 0 ? "cached" : "fetched";
    } catch (error) {
      console.warn(
        `Could not pre-warm tech news for ${utcDateToCalendarDate(contentDate)}:`,
        error instanceof Error ? error.message : error,
      );
      return "failed";
    }
  },
};
