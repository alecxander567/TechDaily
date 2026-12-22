import { prisma } from "../../database/prisma";
import type { Pagination } from "../../shared/utils/pagination";
import {
  attemptInclude,
  challengeDetailInclude,
  challengeSummaryInclude,
} from "../../shared/types/challenge";
import { recordCompletedActivity } from "../progress/activity";

const publishedWhere = { status: "PUBLISHED" } as const;

export const challengesRepository = {
  async listPublished(pagination: Pagination, userId: string) {
    const [items, total] = await Promise.all([
      prisma.codingChallenge.findMany({
        where: publishedWhere,
        orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
        skip: pagination.skip,
        take: pagination.take,
        include: {
          ...challengeSummaryInclude,
          // Only the current user's completed attempt matters for the list badge.
          attempts: {
            where: { userId, status: "COMPLETED" },
            select: { id: true },
            take: 1,
          },
        },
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

  /** Most recent published challenge, used when today's generation fails. */
  findLatestPublished() {
    return prisma.codingChallenge.findFirst({
      where: publishedWhere,
      orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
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

  /** Attempt plus the full challenge text, used to build the AI review prompt. */
  findAttemptForReview(userId: string, challengeId: string, languageId: string) {
    return prisma.userChallengeAttempt.findUnique({
      where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
      include: { challenge: true, language: true },
    });
  },

  updateReview(attemptId: string, verdict: "CORRECT" | "INCORRECT", feedback: string) {
    return prisma.userChallengeAttempt.update({
      where: { id: attemptId },
      data: { verdict, reviewFeedback: feedback, reviewedAt: new Date() },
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

  saveAttempt(
    userId: string,
    challengeId: string,
    languageId: string,
    solutionText: string,
    clearReview = false,
  ) {
    return prisma.userChallengeAttempt.upsert({
      where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
      update: {
        solutionText,
        // A verdict belongs to the text that was reviewed.
        ...(clearReview ? { verdict: null, reviewFeedback: null, reviewedAt: null } : {}),
      },
      create: { userId, challengeId, languageId, solutionText },
      include: attemptInclude,
    });
  },

  /**
   * Completes the attempt (only the first time) and records the day's activity
   * in the same transaction, so progress can never miss a completion.
   */
  completeAttempt(userId: string, challengeId: string, languageId: string, activityDate: Date) {
    return prisma.$transaction(async (tx) => {
      const now = new Date();
      await tx.userChallengeAttempt.updateMany({
        where: { userId, challengeId, languageId, status: "IN_PROGRESS" },
        data: { status: "COMPLETED", completedAt: now },
      });
      const attempt = await tx.userChallengeAttempt.findUniqueOrThrow({
        where: { userId_challengeId_languageId: { userId, challengeId, languageId } },
        include: attemptInclude,
      });
      await recordCompletedActivity(tx, {
        userId,
        activityType: "CHALLENGE_COMPLETED",
        referenceId: attempt.id,
        activityDate,
        completedAt: attempt.completedAt ?? now,
      });
      return attempt;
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
