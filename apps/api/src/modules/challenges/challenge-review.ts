import type { CodingChallenge } from "@prisma/client";
import { z } from "zod";

/** Shape the AI must return when reviewing a submitted solution. */
export const generatedReviewSchema = z.object({
  verdict: z.enum(["CORRECT", "INCORRECT"]),
  feedback: z.string().trim().min(10).max(400),
});

export type GeneratedReview = z.infer<typeof generatedReviewSchema>;

export class ChallengeReviewError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ChallengeReviewError";
  }
}

export interface ReviewPromptSource {
  challenge: Pick<
    CodingChallenge,
    "title" | "description" | "requirements" | "examples" | "referenceSolution" | "difficulty"
  >;
  languageName: string;
  languageReferenceSolution?: string | null;
  solutionText: string;
}

/**
 * Prompt for a careful, beginner-friendly review. The app cannot execute code,
 * so the model reasons about the solution instead of claiming test results.
 */
export function buildReviewPrompt(source: ReviewPromptSource): {
  system: string;
  user: string;
} {
  const system = [
    "You review beginner programming practice solutions for a mobile learning app.",
    "You cannot run code, so reason carefully about what the submitted solution would do.",
    "Return JSON only, with this exact shape:",
    '{"verdict":"CORRECT","feedback":"..."}',
    "Rules:",
    "- verdict is CORRECT only when the solution satisfies every stated requirement and the given examples.",
    "- verdict is INCORRECT when it has a bug, misses a requirement, would not compile, or ignores a stated edge case.",
    "- feedback: 1 to 2 short, direct sentences. State the main reason, then one concrete fix. Skip praise and filler.",
    "- Judge correctness, not style or formatting.",
    "- Do not invent hidden requirements or claim you ran the code.",
    "- Never paste the reference solution verbatim.",
    "- Do not use markdown fences and add no text outside the JSON object.",
  ].join("\n");

  const reference = source.languageReferenceSolution?.trim()
    ? source.languageReferenceSolution
    : source.challenge.referenceSolution;

  const user = [
    `Challenge: ${source.challenge.title}`,
    `Difficulty: ${source.challenge.difficulty}`,
    `Description: ${source.challenge.description}`,
    `Requirements: ${source.challenge.requirements}`,
    `Examples: ${source.challenge.examples}`,
    `Language: ${source.languageName}`,
    `Submitted solution:\n${source.solutionText}`,
    `Reference solution (for comparison only):\n${reference}`,
    "Review the submitted solution now.",
  ].join("\n\n");

  return { system, user };
}

/** Extracts and validates the JSON object from a raw model response. */
export function parseGeneratedReview(raw: string): GeneratedReview {
  const start = raw.indexOf("{");
  const end = raw.lastIndexOf("}");
  if (start === -1 || end <= start) {
    throw new ChallengeReviewError("AI response did not contain a JSON object");
  }

  let json: unknown;
  try {
    json = JSON.parse(raw.slice(start, end + 1));
  } catch {
    throw new ChallengeReviewError("AI response was not valid JSON");
  }

  const parsed = generatedReviewSchema.safeParse(json);
  if (!parsed.success) {
    const reasons = parsed.error.issues.map((issue) => issue.message).join("; ");
    throw new ChallengeReviewError(`AI review failed validation: ${reasons}`);
  }

  return parsed.data;
}
