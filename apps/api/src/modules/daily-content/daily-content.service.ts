import { env } from "../../config/env";
import { toChallengeDetail } from "../../shared/types/challenge";
import { toInsightDetail } from "../../shared/types/insight";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { challengeGenerationService } from "../challenges/challenge-generation.service";
import { challengesRepository } from "../challenges/challenges.repository";
import { insightGenerationService } from "../insights/insight-generation.service";
import { insightsRepository } from "../insights/insights.repository";
import { quizzesRepository } from "../quizzes/quizzes.repository";
import { dailyContentRepository } from "./daily-content.repository";

export const dailyContentService = {
  /**
   * Returns the content published for the current date in the configured
   * content timezone. The MVP uses one global publishing date; per-user
   * timezones are intentionally not applied here.
   */
  async today(userId: string) {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const contentDate = calendarDateToUtc(date);
    const content = await dailyContentRepository.findPublishedByDate(contentDate);

    let challenge = content?.challenge ?? null;
    if (!challenge) {
      try {
        challenge = await challengeGenerationService.ensureForDate(contentDate);
      } catch (error) {
        // The rest of today's content must still load if generation fails.
        console.warn(
          "Could not generate today's challenge:",
          error instanceof Error ? error.message : error,
        );
        // Fall back to the latest published challenge instead of an empty day.
        challenge = await challengesRepository.findLatestPublished();
      }
    }

    let insight = content?.insight ?? null;
    if (!insight) {
      try {
        insight = await insightGenerationService.ensureForDate(contentDate);
      } catch (error) {
        // The challenge must still load when the AI-generated insight fails.
        console.warn(
          "Could not generate today's insight:",
          error instanceof Error ? error.message : error,
        );
        insight = await insightsRepository.findLatestPublished();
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
            quizCompleted: await quizzesRepository.hasSubmittedAttempt(
              userId,
              publishedInsight.id,
            ),
          }
        : null,
    };
  },
};
