import { env } from "../../config/env";
import { toChallengeDetail } from "../../shared/types/challenge";
import { toInsightDetail } from "../../shared/types/insight";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { challengeSourceKeyForDate } from "../challenges/challenge-generation.service";
import { challengesRepository } from "../challenges/challenges.repository";
import { insightSourceKeyForDate } from "../insights/insight-generation.service";
import { insightsRepository } from "../insights/insights.repository";
import { quizzesRepository } from "../quizzes/quizzes.repository";
import { dailyContentRepository } from "./daily-content.repository";

export const dailyContentService = {
  /**
   * Returns the content published for the current date in the configured
   * content timezone. Generated items also count when only one part of the day
   * exists, so each screen can show (and stop offering to generate) its item.
   * This request never waits on the AI provider. The MVP uses one global
   * publishing date; per-user timezones are intentionally not applied here.
   */
  async today(userId: string) {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const contentDate = calendarDateToUtc(date);
    const content = await dailyContentRepository.findPublishedByDate(contentDate);

    let challenge = content?.challenge ?? null;
    if (!challenge) {
      const generated = await challengesRepository.findBySourceKey(
        challengeSourceKeyForDate(contentDate),
      );
      if (generated?.status === "PUBLISHED") {
        challenge = generated;
      }
    }

    let insight = content?.insight ?? null;
    if (!insight) {
      const generated = await insightsRepository.findBySourceKey(
        insightSourceKeyForDate(contentDate),
      );
      if (generated?.status === "PUBLISHED") {
        insight = generated;
      }
    }
    const publishedInsight = insight && insight.status === "PUBLISHED" ? insight : null;

    return {
      date,
      timezonePolicy: content?.timezonePolicy ?? env.CONTENT_TIMEZONE,
      challenge:
        challenge && challenge.status === "PUBLISHED" ? toChallengeDetail(challenge) : null,
      insight: publishedInsight
        ? {
            ...toInsightDetail(publishedInsight),
            quizCompleted: await quizzesRepository.hasSubmittedAttempt(userId, publishedInsight.id),
          }
        : null,
    };
  },
};
