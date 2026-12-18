import { Prisma } from "@prisma/client";
import { getAiProvider } from "../../integrations/ai/ai-provider.factory";
import { AppError } from "../../shared/errors/app-error";
import { utcDateToCalendarDate } from "../../shared/utils/date";
import { isDuplicateTitle } from "../../shared/utils/text";
import { runAuditedGeneration } from "../content-generation/generation-audit";
import {
  buildChallengePrompt,
  ChallengeGenerationError,
  parseGeneratedChallenge,
} from "./challenge-generation";
import { challengesRepository } from "./challenges.repository";

const CHALLENGE_PROMPT_VERSION = 1;

/** One generated challenge per content date, guarded by a unique source key. */
export function challengeSourceKeyForDate(contentDate: Date): string {
  return `ai-daily:${utcDateToCalendarDate(contentDate)}`;
}

// Keep the model's output bounded: a challenge only needs a few language
// versions. Preferred languages come first when they are active.
const MAX_LANGUAGES_PER_CHALLENGE = 3;
const LANGUAGE_PREFERENCE = [
  "java",
  "python",
  "javascript",
  "typescript",
  "go",
  "kotlin",
  "csharp",
  "cpp",
  "rust",
  "sql",
];

function selectPromptLanguages<T extends { slug: string }>(languages: T[]): T[] {
  const rank = (slug: string): number => {
    const index = LANGUAGE_PREFERENCE.indexOf(slug);
    return index === -1 ? LANGUAGE_PREFERENCE.length : index;
  };
  return [...languages]
    .sort((left, right) => rank(left.slug) - rank(right.slug))
    .slice(0, MAX_LANGUAGES_PER_CHALLENGE);
}

function isUniqueConstraintError(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2002";
}

export const challengeGenerationService = {
  /**
   * Returns the AI-generated challenge for a date, generating it once.
   * Called lazily when today's content has no published challenge, so no
   * manual seeding is required.
   */
  async ensureForDate(contentDate: Date) {
    const sourceKey = challengeSourceKeyForDate(contentDate);
    const existing = await challengesRepository.findBySourceKey(sourceKey);
    if (existing) {
      return existing;
    }

    const [languages, recent] = await Promise.all([
      challengesRepository.listActiveLanguages(),
      challengesRepository.listRecentTitles(10),
    ]);

    try {
      const provider = getAiProvider();
      const prompt = buildChallengePrompt({
        contentDate: utcDateToCalendarDate(contentDate),
        languages: selectPromptLanguages(languages).map((language) => ({
          name: language.name,
          slug: language.slug,
        })),
        recentTitles: recent.map((challenge) => challenge.title),
      });

      const draft = await runAuditedGeneration(
        { contentDate, contentType: "CHALLENGE", promptVersion: CHALLENGE_PROMPT_VERSION },
        async () => {
          const raw = await provider.complete(
            [
              { role: "system", content: prompt.system },
              { role: "user", content: prompt.user },
            ],
            { temperature: 0.6, maxTokens: 12000 },
          );

          const parsed = parseGeneratedChallenge(raw);
          if (
            isDuplicateTitle(
              parsed.title,
              recent.map((challenge) => challenge.title),
            )
          ) {
            throw new ChallengeGenerationError("AI returned a duplicate challenge title");
          }
          return parsed;
        },
      );

      const languageBySlug = new Map(languages.map((language) => [language.slug, language]));
      const versions = draft.languageVersions.flatMap((version) => {
        const language = languageBySlug.get(version.languageSlug);
        return language
          ? [
              {
                languageId: language.id,
                starterCode: version.starterCode,
                referenceSolution: version.referenceSolution,
              },
            ]
          : [];
      });

      if (languages.length > 0 && versions.length === 0) {
        throw new ChallengeGenerationError(
          "AI returned no language versions matching the supported languages",
        );
      }

      return await challengesRepository.createGenerated({
        sourceKey,
        title: draft.title,
        description: draft.description,
        difficulty: draft.difficulty,
        category: draft.category,
        requirements: draft.requirements,
        examples: draft.examples,
        referenceSolution: draft.referenceSolution,
        hints: draft.hints,
        versions,
      });
    } catch (error) {
      if (isUniqueConstraintError(error)) {
        const challenge = await challengesRepository.findBySourceKey(sourceKey);
        if (challenge) {
          return challenge;
        }
      }

      console.warn(
        `Challenge generation failed for ${sourceKey}:`,
        error instanceof ChallengeGenerationError || error instanceof Error ? error.message : error,
      );
      throw new AppError(
        503,
        "CHALLENGE_GENERATION_FAILED",
        "The daily challenge could not be generated right now. Please try again.",
      );
    }
  },
};
