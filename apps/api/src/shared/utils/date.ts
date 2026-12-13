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
