import { env } from "../../config/env";
import { hackerNewsClient } from "../../integrations/hacker-news/hacker-news.client";
import { AppError } from "../../shared/errors/app-error";
import { toPublicNewsItem } from "../../shared/types/news";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { newsRepository } from "./news.repository";

const DAILY_STORY_LIMIT = 10;

export const newsService = {
  /**
   * Read-through daily snapshot: the Hacker News APIs are queried once per
   * content date and the result is served from the database afterwards. A
   * scheduled worker can pre-warm the same rows in a later phase.
   */
  async today() {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const contentDate = calendarDateToUtc(date);

    const cached = await newsRepository.findByDate(contentDate);
    if (cached.length > 0) {
      return { date, timezonePolicy: env.CONTENT_TIMEZONE, items: cached.map(toPublicNewsItem) };
    }

    let stories;
    try {
      stories = await hackerNewsClient.fetchDailyStories(DAILY_STORY_LIMIT);
    } catch {
      throw new AppError(502, "NEWS_UNAVAILABLE", "Tech news is temporarily unavailable");
    }

    if (stories.length > 0) {
      await newsRepository.saveForDate(contentDate, stories);
    }

    const stored = await newsRepository.findByDate(contentDate);
    return { date, timezonePolicy: env.CONTENT_TIMEZONE, items: stored.map(toPublicNewsItem) };
  },
};
