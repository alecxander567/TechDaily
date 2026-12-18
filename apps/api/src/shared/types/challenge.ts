import type { Prisma } from "@prisma/client";

export const challengeSummaryInclude = {
  languageVersions: { include: { language: true } },
  _count: { select: { hints: true } },
} satisfies Prisma.CodingChallengeInclude;

export const challengeDetailInclude = {
  hints: { orderBy: { sortOrder: "asc" } },
  languageVersions: { include: { language: true } },
} satisfies Prisma.CodingChallengeInclude;

export const attemptInclude = {
  challenge: { select: { id: true, title: true, difficulty: true } },
  language: true,
} satisfies Prisma.UserChallengeAttemptInclude;

export type ChallengeSummaryPayload = Prisma.CodingChallengeGetPayload<{
  include: typeof challengeSummaryInclude;
}>;

export type ChallengeDetailPayload = Prisma.CodingChallengeGetPayload<{
  include: typeof challengeDetailInclude;
}>;

export type AttemptPayload = Prisma.UserChallengeAttemptGetPayload<{
  include: typeof attemptInclude;
}>;

function toPublicLanguage(language: { id: string; name: string; slug: string }) {
  return { id: language.id, name: language.name, slug: language.slug };
}

export function toChallengeSummary(challenge: ChallengeSummaryPayload) {
  return {
    id: challenge.id,
    title: challenge.title,
    description: challenge.description,
    difficulty: challenge.difficulty,
    category: challenge.category,
    publishedAt: challenge.publishedAt,
    hintsCount: challenge._count.hints,
    languages: challenge.languageVersions.map((version) => toPublicLanguage(version.language)),
  };
}

/**
 * Detail view for users. Hints and the reference solution stay behind their own
 * endpoints so they are only revealed by explicit user action.
 */
export function toChallengeDetail(challenge: ChallengeDetailPayload) {
  return {
    id: challenge.id,
    title: challenge.title,
    description: challenge.description,
    difficulty: challenge.difficulty,
    category: challenge.category,
    publishedAt: challenge.publishedAt,
    requirements: challenge.requirements,
    examples: challenge.examples,
    hintsCount: challenge.hints.length,
    languageVersions: challenge.languageVersions.map((version) => ({
      language: toPublicLanguage(version.language),
      starterCode: version.starterCode,
    })),
  };
}

export function toPublicAttempt(attempt: AttemptPayload) {
  return {
    id: attempt.id,
    challengeId: attempt.challengeId,
    challenge: attempt.challenge,
    languageId: attempt.languageId,
    language: toPublicLanguage(attempt.language),
    solutionText: attempt.solutionText,
    status: attempt.status,
    verdict: attempt.verdict,
    reviewFeedback: attempt.reviewFeedback,
    reviewedAt: attempt.reviewedAt,
    startedAt: attempt.startedAt,
    completedAt: attempt.completedAt,
    updatedAt: attempt.updatedAt,
  };
}
