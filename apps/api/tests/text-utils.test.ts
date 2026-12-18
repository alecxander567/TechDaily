import { describe, expect, it } from "vitest";
import { isDuplicateTitle } from "../src/shared/utils/text";

describe("isDuplicateTitle", () => {
  it("matches titles ignoring case and punctuation", () => {
    expect(isDuplicateTitle("Two Sum!", ["two-sum"])).toBe(true);
    expect(isDuplicateTitle("  Vowel   Counter ", ["Vowel Counter"])).toBe(true);
  });

  it("keeps clearly different titles", () => {
    expect(isDuplicateTitle("Binary Search", ["Two Sum", "Vowel Counter"])).toBe(false);
  });

  it("never treats an empty title as a duplicate", () => {
    expect(isDuplicateTitle("   ", ["Two Sum"])).toBe(false);
  });
});
