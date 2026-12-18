import { addDays } from "../../shared/utils/date";

export interface StreakSummary {
  /** Consecutive active days ending today, or yesterday while today is still open. */
  current: number;
  longest: number;
  lastActivityDate: string | null;
  activeToday: boolean;
}

/**
 * Computes streaks from distinct activity dates (YYYY-MM-DD) and the user's
 * current calendar date. Pure so date-boundary behavior is unit tested without
 * a database or a clock.
 */
export function computeStreak(activityDates: string[], today: string): StreakSummary {
  const uniqueDates = [...new Set(activityDates)].sort();
  const dateSet = new Set(uniqueDates);

  let longest = 0;
  let run = 0;
  let previous: string | null = null;
  for (const date of uniqueDates) {
    run = previous !== null && addDays(previous, 1) === date ? run + 1 : 1;
    longest = Math.max(longest, run);
    previous = date;
  }

  const activeToday = dateSet.has(today);
  // A day without activity yet does not break the streak until it ends.
  let cursor = activeToday ? today : addDays(today, -1);
  let current = 0;
  while (dateSet.has(cursor)) {
    current += 1;
    cursor = addDays(cursor, -1);
  }

  return {
    current,
    longest,
    lastActivityDate: uniqueDates.length > 0 ? (uniqueDates[uniqueDates.length - 1] ?? null) : null,
    activeToday,
  };
}
