import { env } from "../../config/env";
import { toChallengeDetail } from "../../shared/types/challenge";
import { toInsightDetail } from "../../shared/types/insight";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { quizzesRepository } from "../quizzes/quizzes.repository";
import { dailyContentRepository } from "./daily-content.repository";

export const dailyContentService = {
  /**
   * Returns the content published for the current date in the configured
   * content timezone. Generation runs ahead of time in the publishing job, so
   * this request never waits on the AI provider. The MVP uses one global
   * publishing date; per-user timezones are intentionally not applied here.
   */
  async today(userId: string) {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const content = await dailyContentRepository.findPublishedByDate(calendarDateToUtc(date));

    const challenge = content?.challenge ?? null;
    const insight = content?.insight ?? null;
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
