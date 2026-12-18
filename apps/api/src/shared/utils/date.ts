/**
 * Returns the calendar date (YYYY-MM-DD) for `at` in the given IANA timezone.
 * Daily content uses a single global publishing timezone for the MVP.
 */
export function dateInTimeZone(timeZone: string, at: Date = new Date()): string {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(at);
}

/**
 * Converts a YYYY-MM-DD calendar date to the UTC-midnight Date used by DATE
 * columns. Keeping the value at UTC midnight avoids timezone drift between
 * MySQL and PostgreSQL.
 */
export function calendarDateToUtc(isoDate: string): Date {
  return new Date(`${isoDate}T00:00:00.000Z`);
}

/** Formats a DATE column value back to YYYY-MM-DD without applying a timezone. */
export function utcDateToCalendarDate(value: Date): string {
  return value.toISOString().slice(0, 10);
}

/** Adds (or subtracts) whole days to a YYYY-MM-DD calendar date. */
export function addDays(isoDate: string, days: number): string {
  const date = calendarDateToUtc(isoDate);
  date.setUTCDate(date.getUTCDate() + days);
  return utcDateToCalendarDate(date);
}

/** Monday-based start of the week containing `isoDate`. */
export function startOfWeek(isoDate: string): string {
  const day = calendarDateToUtc(isoDate).getUTCDay();
  const daysSinceMonday = (day + 6) % 7;
  return addDays(isoDate, -daysSinceMonday);
}

/** First day of the month containing `isoDate`. */
export function startOfMonth(isoDate: string): string {
  return `${isoDate.slice(0, 7)}-01`;
}

/** Last day of the month containing `isoDate`. */
export function endOfMonth(isoDate: string): string {
  const year = Number(isoDate.slice(0, 4));
  const month = Number(isoDate.slice(5, 7));
  const nextMonth =
    month === 12 ? `${year + 1}-01-01` : `${year}-${String(month + 1).padStart(2, "0")}-01`;
  return addDays(nextMonth, -1);
}
