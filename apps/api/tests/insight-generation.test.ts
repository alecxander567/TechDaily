import { describe, expect, it } from "vitest";
import { INSIGHT_CATEGORY_SLUGS } from "../src/modules/insights/insight-categories";
import {
  buildInsightPrompt,
  parseGeneratedInsight,
} from "../src/modules/insights/insight-generation";

function validInsight() {
  return {
    title: "Understanding idempotency keys",
    categorySlug: "software-engineering",
    introduction:
      "An idempotency key lets a client retry a request without repeating its effect. It matters whenever a timeout hides whether a write happened.",
    body: "A client generates a unique key for each logical operation and sends it with every retry. The server stores the key with the first result and returns that result for later requests with the same key. This turns an ambiguous retry into a safe one. Keys should be scoped to a user or account and expire eventually so storage stays bounded.",
    practicalExample:
      "POST /payments with Idempotency-Key: 7f6c. The first call charges once; a retried call returns the stored receipt.",
    realWorldApplication:
      "Payment APIs, message queues, and mobile apps that retry uploads after a flaky connection.",
    keyTakeaway: "Retries are only safe when the server can recognize a repeated operation.",
  };
}

describe("parseGeneratedInsight", () => {
  it("parses a valid JSON object even with surrounding prose", () => {
    const raw = `Here is the insight:\n${JSON.stringify(validInsight())}\nThanks!`;
    const parsed = parseGeneratedInsight(raw);
    expect(parsed.title).toBe("Understanding idempotency keys");
    expect(parsed.categorySlug).toBe("software-engineering");
  });

  it("rejects an unsupported category", () => {
    const raw = JSON.stringify({ ...validInsight(), categorySlug: "cooking" });
    expect(() => parseGeneratedInsight(raw)).toThrow(/failed validation/);
  });

  it("rejects truncated or missing sections", () => {
    const raw = JSON.stringify({ ...validInsight(), body: "Too short." });
    expect(() => parseGeneratedInsight(raw)).toThrow(/failed validation/);
  });

  it("rejects output without a JSON object", () => {
    expect(() => parseGeneratedInsight("not json at all")).toThrow(/did not contain a JSON object/);
  });

  it("rejects malformed JSON", () => {
    expect(() => parseGeneratedInsight('{"title": "broken",}')).toThrow(/not valid JSON/);
  });
});

describe("buildInsightPrompt", () => {
  it("lists the allowed categories and the recent titles to avoid", () => {
    const prompt = buildInsightPrompt({
      contentDate: "2026-12-18",
      recentTitles: ["Indexes explained", "Idempotency keys"],
      recentCategories: ["databases", "software-engineering"],
    });

    for (const slug of INSIGHT_CATEGORY_SLUGS) {
      expect(prompt.system).toContain(slug);
    }
    expect(prompt.system).toContain("Cloud Computing");
    expect(prompt.user).toContain("2026-12-18");
    expect(prompt.user).toContain("Indexes explained");
    expect(prompt.user).toContain("databases, software-engineering");
  });
});
