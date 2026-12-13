import { env } from "../../config/env";
import { toChallengeDetail } from "../../shared/types/challenge";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { dailyContentRepository } from "./daily-content.repository";

export const dailyContentService = {
  /**
   * Returns the content published for the current date in the configured
   * content timezone. The MVP uses one global publishing date; per-user
   * timezones are intentionally not applied here.
   */
  async today() {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const content = await dailyContentRepository.findPublishedByDate(calendarDateToUtc(date));

    if (!content?.challenge || content.challenge.status !== "PUBLISHED") {
      return { date, timezonePolicy: env.CONTENT_TIMEZONE, challenge: null };
    }

    return {
      date,
      timezonePolicy: content.timezonePolicy,
      challenge: toChallengeDetail(content.challenge),
    };
  },
};
