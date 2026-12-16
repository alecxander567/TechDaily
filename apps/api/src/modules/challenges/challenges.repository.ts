import { prisma } from "../../database/prisma";
import type { Pagination } from "../../shared/utils/pagination";
import {
  attemptInclude,
  challengeDetailInclude,
  challengeSummaryInclude,
} from "../../shared/types/challenge";

const publishedWhere = { status: "PUBLISHED" } as const;

export const challengesRepository = {
  async listPublished(pagination: Pagination) {
    const [items, total] = await Promise.all([
      prisma.codingChallenge.findMany({
        where: publishedWhere,
        orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
        skip: pagination.skip,
        take: pagination.take,
        include: challengeSummaryInclude,
      }),
      prisma.codingChallenge.count({ where: publishedWhere }),
    ]);
    return { items, total };
  },

  findPublishedById(id: string) {
    return prisma.codingChallenge.findFirst({
      where: { id, ...publishedWhere },
      include: challengeDetailInclude,
    });
  },

  listHints(challengeId: string) {
    return prisma.challengeHint.findMany({
      where: { challengeId },
      orderBy: { sortOrder: "asc" },
    });
  },

  findLanguageVersion(challengeId: string, languageId: string) {
    return prisma.challengeLanguageVersion.findUnique({
      where: { challengeId_languageId: { challengeId, languageId } },
      include: { language: true },
    });
  },

  findAttempt(userId: string, challengeId: string, languageId: string) {
    return prisma.userChallengeAttempt.findUnique({
      where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
      include: attemptInclude,
    });
  },

  listAttemptsForChallenge(userId: string, challengeId: string) {
    return prisma.userChallengeAttempt.findMany({
      where: { userId, challengeId },
      orderBy: { updatedAt: "desc" },
      include: attemptInclude,
    });
  },

  saveAttempt(userId: string, challengeId: string, languageId: string, solutionText: string) {
    return prisma.userChallengeAttempt.upsert({
      where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
      update: { solutionText },
      create: { userId, challengeId, languageId, solutionText },
      include: attemptInclude,
    });
  },

  completeAttempt(userId: string, challengeId: string, languageId: string) {
    return prisma.userChallengeAttempt.update({
      where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
      data: { status: "COMPLETED", completedAt: new Date() },
      include: attemptInclude,
    });
  },

  async listAttempts(userId: string, pagination: Pagination) {
    const [items, total] = await Promise.all([
      prisma.userChallengeAttempt.findMany({
        where: { userId },
        orderBy: { updatedAt: "desc" },
        skip: pagination.skip,
        take: pagination.take,
        include: attemptInclude,
      }),
      prisma.userChallengeAttempt.count({ where: { userId } }),
    ]);
    return { items, total };
  },

  findBySourceKey(sourceKey: string) {
    return prisma.codingChallenge.findUnique({
      where: { sourceKey },
      include: challengeDetailInclude,
    });
  },

  listActiveLanguages() {
    return prisma.programmingLanguage.findMany({
      where: { isActive: true },
      orderBy: { name: "asc" },
    });
  },

  listRecentTitles(limit: number) {
    return prisma.codingChallenge.findMany({
      orderBy: { createdAt: "desc" },
      take: limit,
      select: { title: true },
    });
  },

  /** Saves one generated challenge with its hints and language versions. */
  createGenerated(input: {
    sourceKey: string;
    title: string;
    description: string;
    difficulty: "EASY" | "MEDIUM" | "HARD";
    category: string;
    requirements: string;
    examples: string;
    referenceSolution: string;
    hints: string[];
    versions: { languageId: string; starterCode: string; referenceSolution: string }[];
  }) {
    return prisma.codingChallenge.create({
      data: {
        sourceKey: input.sourceKey,
        title: input.title,
        description: input.description,
        difficulty: input.difficulty,
        category: input.category,
        requirements: input.requirements,
        examples: input.examples,
        referenceSolution: input.referenceSolution,
        status: "PUBLISHED",
        publishedAt: new Date(),
        hints: {
          create: input.hints.map((content, index) => ({
            content,
            sortOrder: index + 1,
          })),
        },
        languageVersions: { create: input.versions },
      },
      include: challengeDetailInclude,
    });
  },
};
