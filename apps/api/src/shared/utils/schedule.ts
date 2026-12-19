import { isValidTimeZone } from "./timezone";

const CLOCK_PATTERN = /^([01]\d|2[0-3]):([0-5]\d)$/;

export interface ClockTime {
  hours: number;
  minutes: number;
}

interface DateTimeParts {
  year: number;
  month: number;
  day: number;
  hour: number;
  minute: number;
  second: number;
}

/** Parses an HH:MM (24-hour) clock value. Throws on anything else. */
export function parseClockTime(value: string): ClockTime {
  const match = CLOCK_PATTERN.exec(value);
  if (!match) {
    throw new Error(`Invalid time "${value}". Expected HH:MM (24-hour).`);
  }
  return { hours: Number(match[1]), minutes: Number(match[2]) };
}

function dateTimeParts(timeZone: string, at: Date): DateTimeParts {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone,
    hourCycle: "h23",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).formatToParts(at);

  const value = (type: Intl.DateTimeFormatPartTypes): number => {
    const part = parts.find((candidate) => candidate.type === type);
    return part ? Number(part.value) : 0;
  };

  return {
    year: value("year"),
    month: value("month"),
    day: value("day"),
    hour: value("hour"),
    minute: value("minute"),
    second: value("second"),
  };
}

/** Offset of the timezone from UTC at the given instant, in milliseconds. */
function timeZoneOffsetMs(timeZone: string, at: Date): number {
  const parts = dateTimeParts(timeZone, at);
  const asUtc = Date.UTC(
    parts.year,
    parts.month - 1,
    parts.day,
    parts.hour,
    parts.minute,
    parts.second,
  );
  // Intl formats with second precision, so compare against the truncated instant.
  return asUtc - Math.floor(at.getTime() / 1000) * 1000;
}

/**
 * Converts a wall-clock time on a calendar date in `timeZone` to a UTC instant.
 * The offset is looked up twice so dates near a DST transition still resolve;
 * a time that does not exist (spring forward) shifts to the next valid time.
 */
function resolveLocalInstant(
  timeZone: string,
  date: { year: number; month: number; day: number },
  clock: ClockTime,
): number {
  const naive = Date.UTC(date.year, date.month - 1, date.day, clock.hours, clock.minutes);
  let instant = naive;
  for (let attempt = 0; attempt < 2; attempt += 1) {
    instant = naive - timeZoneOffsetMs(timeZone, new Date(instant));
  }
  return instant;
}

/**
 * Next occurrence of a daily HH:MM wall-clock time in an IANA timezone, strictly
 * after `from`. Used by the scheduler and content job to decide when to run.
 */
export function nextOccurrence(timeZone: string, clock: string, from: Date = new Date()): Date {
  if (!isValidTimeZone(timeZone)) {
    throw new Error(`Invalid timezone "${timeZone}".`);
  }
  const target = parseClockTime(clock);
  const local = dateTimeParts(timeZone, from);
  const targetMinutes = target.hours * 60 + target.minutes;
  const localMinutes = local.hour * 60 + local.minute;

  let date = { year: local.year, month: local.month, day: local.day };
  // At exactly the target minute the next run is tomorrow: runs are strictly after.
  if (localMinutes >= targetMinutes) {
    const nextDay = new Date(Date.UTC(date.year, date.month - 1, date.day + 1));
    date = {
      year: nextDay.getUTCFullYear(),
      month: nextDay.getUTCMonth() + 1,
      day: nextDay.getUTCDate(),
    };
  }

  let instant = resolveLocalInstant(timeZone, date, target);
  if (instant <= from.getTime()) {
    const nextDay = new Date(Date.UTC(date.year, date.month - 1, date.day + 1));
    instant = resolveLocalInstant(
      timeZone,
      {
        year: nextDay.getUTCFullYear(),
        month: nextDay.getUTCMonth() + 1,
        day: nextDay.getUTCDate(),
      },
      target,
    );
  }
  return new Date(instant);
}
