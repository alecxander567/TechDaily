import { describe, expect, it } from "vitest";
import {
  buildReviewPrompt,
  parseGeneratedReview,
} from "../src/modules/challenges/challenge-review";

const challenge = {
  title: "Sum two numbers",
  description: "Add two integers and return the result.",
  requirements: "- Read two integers\n- Print their sum",
  examples: "2 3 -> 5",
  referenceSolution: "int sum = a + b;",
  difficulty: "EASY" as const,
};

function validReview() {
  return {
    verdict: "CORRECT",
    feedback:
      "Nice work: you read both numbers and print their sum. The logic matches the examples.",
  };
}

describe("parseGeneratedReview", () => {
  it("parses a valid review", () => {
    const parsed = parseGeneratedReview(JSON.stringify(validReview()));
    expect(parsed.verdict).toBe("CORRECT");
  });

  it("rejects an unknown verdict", () => {
    const raw = JSON.stringify({ ...validReview(), verdict: "MAYBE" });
    expect(() => parseGeneratedReview(raw)).toThrow(/failed validation/);
  });

  it("rejects feedback that is too short", () => {
    const raw = JSON.stringify({ ...validReview(), feedback: "Wrong." });
    expect(() => parseGeneratedReview(raw)).toThrow(/failed validation/);
  });

  it("rejects output without JSON", () => {
    expect(() => parseGeneratedReview("looks good to me")).toThrow(/did not contain a JSON object/);
  });
});

describe("buildReviewPrompt", () => {
  it("includes the challenge, the submitted solution, and the reference", () => {
    const prompt = buildReviewPrompt({
      challenge,
      languageName: "Java",
      languageReferenceSolution: "public int sum(int a, int b) { return a + b; }",
      solutionText: "return a - b;",
    });

    expect(prompt.user).toContain("Sum two numbers");
    expect(prompt.user).toContain("return a - b;");
    expect(prompt.user).toContain("public int sum(int a, int b)");
    expect(prompt.user).toContain("Java");
    expect(prompt.system).toContain("cannot run code");
  });
});
