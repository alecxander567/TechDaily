import { describe, expect, it } from "vitest";
import { nextOccurrence, parseClockTime } from "../src/shared/utils/schedule";

describe("parseClockTime", () => {
  it("parses a 24-hour clock value", () => {
    expect(parseClockTime("06:05")).toEqual({ hours: 6, minutes: 5 });
    expect(parseClockTime("23:59")).toEqual({ hours: 23, minutes: 59 });
  });

  it("rejects invalid values", () => {
    expect(() => parseClockTime("24:00")).toThrow();
    expect(() => parseClockTime("6:05")).toThrow();
    expect(() => parseClockTime("06:60")).toThrow();
  });
});

describe("nextOccurrence", () => {
  it("returns the same day when the time is still ahead", () => {
    // 05:00 in Asia/Manila, target 06:00.
    const from = new Date("2026-12-18T21:00:00.000Z");
    expect(nextOccurrence("Asia/Manila", "06:00", from)).toEqual(
      new Date("2026-12-18T22:00:00.000Z"),
    );
  });

  it("rolls to the next day when the time already passed", () => {
    // 08:00 in Asia/Manila, target 06:00.
    const from = new Date("2026-12-19T00:00:00.000Z");
    expect(nextOccurrence("Asia/Manila", "06:00", from)).toEqual(
      new Date("2026-12-19T22:00:00.000Z"),
    );
  });

  it("is strictly after the current instant", () => {
    // Exactly 06:00 in Asia/Manila.
    const from = new Date("2026-12-18T22:00:00.000Z");
    expect(nextOccurrence("Asia/Manila", "06:00", from)).toEqual(
      new Date("2026-12-19T22:00:00.000Z"),
    );
  });

  it("handles UTC", () => {
    const from = new Date("2026-12-18T07:30:00.000Z");
    expect(nextOccurrence("UTC", "08:00", from)).toEqual(new Date("2026-12-18T08:00:00.000Z"));
  });

  it("uses the post-transition offset on the spring-forward day", () => {
    // 2026-03-08: New York moves from EST (-5) to EDT (-4) at 02:00.
    const from = new Date("2026-03-08T05:00:00.000Z"); // 00:00 EST
    expect(nextOccurrence("America/New_York", "06:00", from)).toEqual(
      new Date("2026-03-08T10:00:00.000Z"), // 06:00 EDT
    );
  });

  it("uses the post-transition offset on the fall-back day", () => {
    // 2026-11-01: New York moves from EDT (-4) back to EST (-5).
    const from = new Date("2026-11-01T04:30:00.000Z"); // 00:30 EDT
    expect(nextOccurrence("America/New_York", "06:00", from)).toEqual(
      new Date("2026-11-01T11:00:00.000Z"), // 06:00 EST
    );
  });

  it("rejects an invalid timezone", () => {
    expect(() => nextOccurrence("Mars/Olympus", "06:00")).toThrow();
  });
});
