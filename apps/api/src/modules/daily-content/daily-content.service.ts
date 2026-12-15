import { env } from "../../config/env";
import { toChallengeDetail } from "../../shared/types/challenge";
import { toInsightDetail } from "../../shared/types/insight";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { insightGenerationService } from "../insights/insight-generation.service";
import { dailyContentRepository } from "./daily-content.repository";

export const dailyContentService = {
  /**
   * Returns the content published for the current date in the configured
   * content timezone. The MVP uses one global publishing date; per-user
   * timezones are intentionally not applied here.
   */
  async today() {
    const date = dateInTimeZone(env.CONTENT_TIMEZONE);
    const contentDate = calendarDateToUtc(date);
    const content = await dailyContentRepository.findPublishedByDate(contentDate);

    let insight = content?.insight ?? null;
    if (!insight) {
      try {
        insight = await insightGenerationService.ensureForDate(contentDate);
      } catch (error) {
        // The challenge must still load when the GitHub-sourced insight fails.
        console.warn(
          "Could not generate today's insight:",
          error instanceof Error ? error.message : error,
        );
      }
    }

    return {
      date,
      timezonePolicy: content?.timezonePolicy ?? env.CONTENT_TIMEZONE,
      challenge:
        content?.challenge && content.challenge.status === "PUBLISHED"
          ? toChallengeDetail(content.challenge)
          : null,
      insight: insight && insight.status === "PUBLISHED" ? toInsightDetail(insight) : null,
    };
  },
};
