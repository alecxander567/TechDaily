import { env } from "../../config/env";
import { utcDateToCalendarDate } from "../../shared/utils/date";
import {
  challengeGenerationService,
  challengeSourceKeyForDate,
} from "../challenges/challenge-generation.service";
import { challengesRepository } from "../challenges/challenges.repository";
import {
  insightGenerationService,
  insightSourceKeyForDate,
} from "../insights/insight-generation.service";
import { insightsRepository } from "../insights/insights.repository";
import { newsService } from "../news/news.service";
import { dailyContentRepository } from "./daily-content.repository";

export type ContentPartResult = "created" | "existing" | "failed";
export type NewsPrewarmResult = "cached" | "fetched" | "failed";

export interface PublishResult {
  contentDate: string;
  status: "PUBLISHED" | "ALREADY_PUBLISHED" | "FAILED";
  challenge: ContentPartResult;
  insight: ContentPartResult;
  news: NewsPrewarmResult;
  errors: string[];
}

function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

export const dailyContentPublisher = {
  /**
   * Prepares and publishes one day of content. Generation is idempotent per
   * date (unique source keys), and the `daily_contents` row is upserted on its
   * unique content date, so retries and concurrent workers are safe.
   *
   * A day is published only when both the challenge and the insight exist.
   * A failed generation leaves an already published day untouched.
   */
  async publishForDate(contentDate: Date, now: Date = new Date()): Promise<PublishResult> {
    const date = utcDateToCalendarDate(contentDate);
    const existing = await dailyContentRepository.findByDate(contentDate);
    const errors: string[] = [];

    if (existing?.status === "PUBLISHED" && existing.challengeId && existing.insightId) {
      const news = await newsService.prewarmForDate(contentDate);
      return {
        contentDate: date,
        status: "ALREADY_PUBLISHED",
        challenge: "existing",
        insight: "existing",
        news,
        errors,
      };
    }

    let challengeId = existing?.challengeId ?? null;
    let challenge: ContentPartResult = challengeId ? "existing" : "failed";
    if (!challengeId) {
      try {
        challengeId = (await challengeGenerationService.ensureForDate(contentDate)).id;
        challenge = "created";
      } catch (error) {
        errors.push(`challenge: ${errorMessage(error)}`);
      }
    }

    let insightId = existing?.insightId ?? null;
    let insight: ContentPartResult = insightId ? "existing" : "failed";
    if (!insightId) {
      try {
        insightId = (await insightGenerationService.ensureForDate(contentDate)).id;
        insight = "created";
      } catch (error) {
        errors.push(`insight: ${errorMessage(error)}`);
      }
    }

    const news = await newsService.prewarmForDate(contentDate);

    if (challengeId && insightId) {
      await dailyContentRepository.upsert({
        contentDate,
        timezonePolicy: env.CONTENT_TIMEZONE,
        status: "PUBLISHED",
        challengeId,
        insightId,
        // Keep the original publication instant when a partial day is completed.
        publishedAt: existing?.publishedAt ?? now,
      });
      return { contentDate: date, status: "PUBLISHED", challenge, insight, news, errors };
    }

    // Never downgrade a day that is already live; only record the failure.
    if (existing?.status !== "PUBLISHED") {
      await dailyContentRepository.upsert({
        contentDate,
        timezonePolicy: env.CONTENT_TIMEZONE,
        status: "FAILED",
        challengeId,
        insightId,
        publishedAt: null,
      });
    }
    return { contentDate: date, status: "FAILED", challenge, insight, news, errors };
  },

  /**
   * Links today's generated challenge and insight once both exist. Used after
   * an on-demand generation so "Today" shows the day as soon as both parts are
   * present. Returns null while one part is still missing.
   */
  async linkIfComplete(contentDate: Date, now: Date = new Date()) {
    const existing = await dailyContentRepository.findByDate(contentDate);
    if (existing?.status === "PUBLISHED" && existing.challengeId && existing.insightId) {
      return existing;
    }

    const [challenge, insight] = await Promise.all([
      challengesRepository.findBySourceKey(challengeSourceKeyForDate(contentDate)),
      insightsRepository.findBySourceKey(insightSourceKeyForDate(contentDate)),
    ]);
    const challengeId = existing?.challengeId ?? challenge?.id ?? null;
    const insightId = existing?.insightId ?? insight?.id ?? null;
    if (!challengeId || !insightId) {
      return null;
    }

    return dailyContentRepository.upsert({
      contentDate,
      timezonePolicy: env.CONTENT_TIMEZONE,
      status: "PUBLISHED",
      challengeId,
      insightId,
      publishedAt: existing?.publishedAt ?? now,
    });
  },
};
