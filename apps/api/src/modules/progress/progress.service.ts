import {
  addDays,
  calendarDateToUtc,
  dateInTimeZone,
  endOfMonth,
  startOfMonth,
  startOfWeek,
  utcDateToCalendarDate,
} from "../../shared/utils/date";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { safeTimeZone } from "../../shared/utils/timezone";
import { preferencesRepository } from "../preferences/preferences.repository";
import { progressRepository } from "./progress.repository";
import { computeStreak } from "./progress.streak";

async function timezoneForUser(userId: string): Promise<string> {
  const preference = await preferencesRepository.findByUserId(userId);
  return safeTimeZone(preference?.timezone);
}

/** Counts activities between two calendar dates, inclusive. */
async function summarizeRange(userId: string, startDate: string, endDate: string) {
  const range = {
    gte: calendarDateToUtc(startDate),
    lte: calendarDateToUtc(endDate),
  };
  const [counts, activeDays] = await Promise.all([
    progressRepository.countByType(userId, range),
    progressRepository.activeDaysInRange(userId, range),
  ]);

  return {
    startDate,
    endDate,
    activeDays,
    challengesCompleted: counts.CHALLENGE_COMPLETED ?? 0,
    quizzesCompleted: counts.QUIZ_COMPLETED ?? 0,
  };
}

export const progressService = {
  /**
   * Streak and totals for the user. All figures come from persisted activity
   * rows, so repeating the request never changes the result until new activity
   * is recorded. Dates are evaluated in the user's own timezone.
   */
  async overview(userId: string) {
    const timezone = await timezoneForUser(userId);
    const today = dateInTimeZone(timezone);
    const weekStart = startOfWeek(today);
    const monthStart = startOfMonth(today);

    const [dates, counts, thisWeek, thisMonth, quizTotals] = await Promise.all([
      progressRepository.distinctActivityDates(userId),
      progressRepository.countByType(userId),
      summarizeRange(userId, weekStart, addDays(weekStart, 6)),
      summarizeRange(userId, monthStart, endOfMonth(today)),
      progressRepository.quizScoreTotals(userId),
    ]);

    return {
      timezone,
      today,
      streak: computeStreak(dates.map(utcDateToCalendarDate), today),
      totals: {
        activeDays: dates.length,
        challengesCompleted: counts.CHALLENGE_COMPLETED ?? 0,
        quizzesCompleted: counts.QUIZ_COMPLETED ?? 0,
        quizAveragePercent:
          quizTotals.questions > 0
            ? Math.round((quizTotals.score / quizTotals.questions) * 100)
            : null,
      },
      thisWeek,
      thisMonth,
    };
  },

  async streak(userId: string) {
    const timezone = await timezoneForUser(userId);
    const today = dateInTimeZone(timezone);
    const dates = await progressRepository.distinctActivityDates(userId);
    return {
      timezone,
      today,
      ...computeStreak(dates.map(utcDateToCalendarDate), today),
    };
  },

  async history(userId: string, pagination: Pagination) {
    const { items, total } = await progressRepository.listActivities(userId, pagination);

    const challengeIds = items
      .filter((activity) => activity.activityType === "CHALLENGE_COMPLETED")
      .map((activity) => activity.referenceId);
    const quizIds = items
      .filter((activity) => activity.activityType === "QUIZ_COMPLETED")
      .map((activity) => activity.referenceId);

    const [challengeAttempts, quizAttempts] = await Promise.all([
      challengeIds.length > 0
        ? progressRepository.findChallengeAttempts(userId, challengeIds)
        : Promise.resolve([]),
      quizIds.length > 0
        ? progressRepository.findQuizAttempts(userId, quizIds)
        : Promise.resolve([]),
    ]);
    const challengeById = new Map(
      challengeAttempts.map((attempt) => [attempt.id, attempt.challenge]),
    );
    const quizById = new Map(quizAttempts.map((attempt) => [attempt.id, attempt]));

    const entries = items.map((activity) => {
      const base = {
        id: activity.id,
        activityType: activity.activityType,
        activityDate: utcDateToCalendarDate(activity.activityDate),
        completedAt: activity.completedAt,
        referenceId: activity.referenceId,
      };

      if (activity.activityType === "CHALLENGE_COMPLETED") {
        const challenge = challengeById.get(activity.referenceId);
        return {
          ...base,
          title: challenge?.title ?? null,
          detail: challenge ? `${challenge.difficulty} · ${challenge.category}` : null,
        };
      }

      const quiz = quizById.get(activity.referenceId);
      return {
        ...base,
        title: quiz?.insight.title ?? null,
        detail: quiz ? `${quiz.score} of ${quiz.totalQuestions} correct` : null,
      };
    });

    return paginated(entries, total, pagination);
  },
};
