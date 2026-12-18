import { describe, expect, it } from "vitest";
import { addDays, endOfMonth, startOfMonth, startOfWeek } from "../src/shared/utils/date";
import { computeStreak } from "../src/modules/progress/progress.streak";

describe("computeStreak", () => {
  it("returns an empty streak without activity", () => {
    expect(computeStreak([], "2026-12-18")).toEqual({
      current: 0,
      longest: 0,
      lastActivityDate: null,
      activeToday: false,
    });
  });

  it("counts consecutive days ending today", () => {
    const summary = computeStreak(["2026-12-16", "2026-12-17", "2026-12-18"], "2026-12-18");
    expect(summary).toMatchObject({ current: 3, longest: 3, activeToday: true });
    expect(summary.lastActivityDate).toBe("2026-12-18");
  });

  it("keeps the streak alive while today has no activity yet", () => {
    const summary = computeStreak(["2026-12-16", "2026-12-17"], "2026-12-18");
    expect(summary).toMatchObject({ current: 2, longest: 2, activeToday: false });
  });

  it("breaks the current streak after a missed day but keeps the longest", () => {
    const summary = computeStreak(
      ["2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13", "2026-12-17"],
      "2026-12-18",
    );
    expect(summary).toMatchObject({ current: 1, longest: 4, activeToday: false });
  });

  it("ignores duplicate dates and handles month and year boundaries", () => {
    const summary = computeStreak(
      ["2026-12-30", "2026-12-30", "2026-12-31", "2027-01-01"],
      "2027-01-01",
    );
    expect(summary).toMatchObject({ current: 3, longest: 3, activeToday: true });
  });

  it("does not let a future date extend today's streak", () => {
    const summary = computeStreak(["2026-12-18", "2026-12-19"], "2026-12-18");
    expect(summary).toMatchObject({ current: 1, longest: 2, activeToday: true });
  });
});

describe("calendar date helpers", () => {
  it("adds and subtracts days across month boundaries", () => {
    expect(addDays("2026-12-31", 1)).toBe("2027-01-01");
    expect(addDays("2027-01-01", -1)).toBe("2026-12-31");
    expect(addDays("2026-03-01", -1)).toBe("2026-02-28");
  });

  it("uses Monday as the start of the week", () => {
    // 2026-12-18 is a Friday.
    expect(startOfWeek("2026-12-18")).toBe("2026-12-14");
    expect(startOfWeek("2026-12-14")).toBe("2026-12-14");
    expect(startOfWeek("2026-12-20")).toBe("2026-12-14");
  });

  it("computes month boundaries including leap years", () => {
    expect(startOfMonth("2026-12-18")).toBe("2026-12-01");
    expect(endOfMonth("2026-12-18")).toBe("2026-12-31");
    expect(endOfMonth("2028-02-10")).toBe("2028-02-29");
    expect(endOfMonth("2026-02-10")).toBe("2026-02-28");
  });
});
