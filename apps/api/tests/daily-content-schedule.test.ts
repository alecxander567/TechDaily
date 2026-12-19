import { describe, expect, it } from "vitest";
import { env } from "../src/config/env";
import {
  isValidCalendarDate,
  parseDateArgument,
  resolveContentDate,
} from "../src/jobs/daily-content.schedule";
import { dateInTimeZone } from "../src/shared/utils/date";

describe("daily content job arguments", () => {
  it("resolves the content date in the content timezone by default", () => {
    const now = new Date("2026-12-18T21:00:00.000Z");
    expect(resolveContentDate(undefined, now)).toBe(dateInTimeZone(env.CONTENT_TIMEZONE, now));
  });

  it("accepts an explicit calendar date", () => {
    expect(resolveContentDate("2026-12-20")).toBe("2026-12-20");
  });

  it("rejects impossible or malformed dates", () => {
    expect(() => resolveContentDate("2026-02-30")).toThrow();
    expect(() => resolveContentDate("20-12-2026")).toThrow();
  });

  it("parses --date in both supported forms", () => {
    expect(parseDateArgument(["--date=2026-12-20"])).toBe("2026-12-20");
    expect(parseDateArgument(["--date", "2026-12-20"])).toBe("2026-12-20");
    expect(parseDateArgument([])).toBeUndefined();
    expect(() => parseDateArgument(["--date"])).toThrow();
  });

  it("validates calendar dates", () => {
    expect(isValidCalendarDate("2026-12-20")).toBe(true);
    expect(isValidCalendarDate("2026-13-01")).toBe(false);
    expect(isValidCalendarDate("not-a-date")).toBe(false);
  });
});
