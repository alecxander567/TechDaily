import { env } from "../config/env";
import { calendarDateToUtc, dateInTimeZone, utcDateToCalendarDate } from "../shared/utils/date";

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

/** True for a real YYYY-MM-DD calendar date (rejects 2026-02-30 and friends). */
export function isValidCalendarDate(value: string): boolean {
  if (!DATE_PATTERN.test(value)) {
    return false;
  }
  const parsed = calendarDateToUtc(value);
  return !Number.isNaN(parsed.getTime()) && utcDateToCalendarDate(parsed) === value;
}

/**
 * Reads `--date=YYYY-MM-DD` or `--date YYYY-MM-DD` from job arguments. Without
 * it the job targets the current date in the content timezone.
 */
export function parseDateArgument(argv: string[]): string | undefined {
  for (let index = 0; index < argv.length; index += 1) {
    const argument = argv[index] ?? "";
    if (argument === "--date") {
      const value = argv[index + 1];
      if (!value) {
        throw new Error("--date requires a value (YYYY-MM-DD)");
      }
      return value;
    }
    if (argument.startsWith("--date=")) {
      return argument.slice("--date=".length);
    }
  }
  return undefined;
}

/** Resolves the content date for a job run, validating an explicit override. */
export function resolveContentDate(value: string | undefined, now: Date = new Date()): string {
  if (value === undefined) {
    return dateInTimeZone(env.CONTENT_TIMEZONE, now);
  }
  if (!isValidCalendarDate(value)) {
    throw new Error(`Invalid content date "${value}". Expected YYYY-MM-DD.`);
  }
  return value;
}
