import { z } from "zod";

const generatedLanguageVersionSchema = z.object({
  languageSlug: z.string().trim().min(1).max(40),
  starterCode: z.string().trim().min(10).max(4000),
  referenceSolution: z.string().trim().min(10).max(8000),
});

/**
 * Shape the AI must return for a daily coding challenge. Structural checks
 * here are backed by semantic checks so a malformed challenge is never saved.
 */
export const generatedChallengeSchema = z
  .object({
    title: z.string().trim().min(5).max(120),
    description: z.string().trim().min(20).max(1500),
    difficulty: z.enum(["EASY", "MEDIUM", "HARD"]),
    category: z.string().trim().min(2).max(60),
    requirements: z.string().trim().min(20).max(2000),
    examples: z.string().trim().min(10).max(2000),
    referenceSolution: z.string().trim().min(20).max(4000),
    hints: z.array(z.string().trim().min(10).max(400)).min(2).max(4),
    languageVersions: z.array(generatedLanguageVersionSchema).min(1).max(4),
  })
  .superRefine((challenge, ctx) => {
    const seenHints = new Set<string>();
    challenge.hints.forEach((hint, index) => {
      const key = hint.toLowerCase();
      if (seenHints.has(key)) {
        ctx.addIssue({
          code: "custom",
          path: ["hints", index],
          message: "Duplicate hint",
        });
      }
      seenHints.add(key);
    });

    const seenSlugs = new Set<string>();
    challenge.languageVersions.forEach((version, index) => {
      if (seenSlugs.has(version.languageSlug)) {
        ctx.addIssue({
          code: "custom",
          path: ["languageVersions", index, "languageSlug"],
          message: "Duplicate language",
        });
      }
      seenSlugs.add(version.languageSlug);

      if (version.starterCode === version.referenceSolution) {
        ctx.addIssue({
          code: "custom",
          path: ["languageVersions", index, "referenceSolution"],
          message: "The reference solution must differ from the starter code",
        });
      }
    });
  });

export type GeneratedChallenge = z.infer<typeof generatedChallengeSchema>;

export class ChallengeGenerationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ChallengeGenerationError";
  }
}

export interface ChallengePromptSource {
  contentDate: string;
  languages: { name: string; slug: string }[];
  recentTitles: string[];
}

/** Prompt for one practical, manually-solved daily challenge in strict JSON. */
export function buildChallengePrompt(source: ChallengePromptSource): {
  system: string;
  user: string;
} {
  const system = [
    "You write one daily manual coding challenge for a mobile learning app.",
    "The user writes the solution by hand; the app never executes code.",
    "Return JSON only, with this exact shape:",
    '{"title":"...","description":"...","difficulty":"EASY","category":"...","requirements":"...","examples":"...","referenceSolution":"...","hints":["..."],"languageVersions":[{"languageSlug":"java","starterCode":"...","referenceSolution":"..."}]}',
    "Rules:",
    "- difficulty is one of EASY, MEDIUM, HARD; default to EASY.",
    "- Target beginners: use very basic, school-style problems (loops, conditionals, arrays, strings, simple math, functions).",
    "- Avoid LeetCode-style algorithm puzzles, obscure data structures, dynamic programming, and competitive-programming tricks.",
    "- The task must be solvable in 10-20 minutes and ask for one clear behavior.",
    "- Explain every requirement in plain language; do not assume advanced terminology.",
    "- hints: 2 to 4 progressive hints that do not give away the full solution; never return an empty array.",
    "- languageVersions: at least one entry, and one entry per requested language, using its exact slug; never return an empty array.",
    "- starterCode compiles/runs but leaves the core work as a TODO.",
    "- referenceSolution is complete, idiomatic, and different from the starter code.",
    "- requirements and examples must be consistent with the reference solution.",
    "- Do not use markdown fences or add any text outside the JSON object.",
  ].join("\n");

  const user = [
    `Content date: ${source.contentDate}`,
    `Languages to provide: ${
      source.languages.length > 0
        ? source.languages.map((language) => `${language.name} (${language.slug})`).join(", ")
        : "none available"
    }`,
    source.recentTitles.length > 0
      ? `Recently used challenge titles (avoid repeating them closely):\n- ${source.recentTitles.join("\n- ")}`
      : "There are no previous challenges yet.",
    "Write today's challenge now.",
  ].join("\n\n");

  return { system, user };
}

/** Extracts and validates the JSON object from a raw model response. */
export function parseGeneratedChallenge(raw: string): GeneratedChallenge {
  const start = raw.indexOf("{");
  const end = raw.lastIndexOf("}");
  if (start === -1 || end <= start) {
    throw new ChallengeGenerationError("AI response did not contain a JSON object");
  }

  let json: unknown;
  try {
    json = JSON.parse(raw.slice(start, end + 1));
  } catch {
    throw new ChallengeGenerationError("AI response was not valid JSON");
  }

  const parsed = generatedChallengeSchema.safeParse(json);
  if (!parsed.success) {
    const reasons = parsed.error.issues.map((issue) => issue.message).join("; ");
    throw new ChallengeGenerationError(`AI challenge failed validation: ${reasons}`);
  }

  return parsed.data;
}
