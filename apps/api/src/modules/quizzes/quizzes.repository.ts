import type { Prisma } from "@prisma/client";
import { prisma } from "../../database/prisma";
import { quizQuestionInclude } from "../../shared/types/quiz";
import type { Pagination } from "../../shared/utils/pagination";
import { recordCompletedActivity } from "../progress/activity";
import type { GeneratedQuiz } from "./quiz-generation";

const attemptWithResponsesInclude = {
  responses: {
    include: {
      selectedOption: true,
      question: {
        include: {
          options: { orderBy: { sortOrder: "asc" } },
        },
      },
    },
  },
} satisfies Prisma.QuizAttemptInclude;

export type QuizAttemptWithResponses = Prisma.QuizAttemptGetPayload<{
  include: typeof attemptWithResponsesInclude;
}>;

const attemptSummarySelect = {
  id: true,
  score: true,
  totalQuestions: true,
  startedAt: true,
  submittedAt: true,
} satisfies Prisma.QuizAttemptSelect;

export const quizzesRepository = {
  findPublishedInsight(insightId: string) {
    return prisma.techInsight.findFirst({
      where: { id: insightId, status: "PUBLISHED" },
    });
  },

  findQuestionsByInsight(insightId: string) {
    return prisma.quizQuestion.findMany({
      where: { insightId },
      include: quizQuestionInclude,
      orderBy: { sortOrder: "asc" },
    });
  },

  /** Full options including answer keys, used only for server-side scoring. */
  findQuestionsWithAnswers(insightId: string) {
    return prisma.quizQuestion.findMany({
      where: { insightId },
      include: { options: { orderBy: { sortOrder: "asc" } } },
      orderBy: { sortOrder: "asc" },
    });
  },

  /**
   * Persists a generated quiz as one unit. The unique [insightId, sortOrder]
   * constraint makes concurrent generation attempts safe: the loser rolls
   * back and re-reads the winner's questions.
   */
  createQuiz(insightId: string, quiz: GeneratedQuiz) {
    return prisma.$transaction(async (tx) => {
      for (const [questionIndex, question] of quiz.questions.entries()) {
        await tx.quizQuestion.create({
          data: {
            insightId,
            questionText: question.questionText,
            explanation: question.explanation,
            sortOrder: questionIndex + 1,
            options: {
              create: question.options.map((option, optionIndex) => ({
                optionText: option.optionText,
                isCorrect: option.isCorrect,
                sortOrder: optionIndex + 1,
              })),
            },
          },
        });
      }

      return tx.quizQuestion.findMany({
        where: { insightId },
        include: quizQuestionInclude,
        orderBy: { sortOrder: "asc" },
      });
    });
  },

  findOpenAttempt(userId: string, insightId: string) {
    return prisma.quizAttempt.findFirst({
      where: { userId, insightId, submittedAt: null },
      orderBy: { startedAt: "desc" },
    });
  },

  createAttempt(userId: string, insightId: string, totalQuestions: number) {
    return prisma.quizAttempt.create({
      data: { userId, insightId, totalQuestions },
    });
  },

  /** True when the user has already submitted a quiz for this insight. */
  async hasSubmittedAttempt(userId: string, insightId: string): Promise<boolean> {
    const attempt = await prisma.quizAttempt.findFirst({
      where: { userId, insightId, submittedAt: { not: null } },
      select: { id: true },
    });
    return attempt !== null;
  },

  /** Ownership is part of the query so another user's attempt is invisible. */
  findAttemptForUser(attemptId: string, userId: string) {
    return prisma.quizAttempt.findFirst({
      where: { id: attemptId, userId },
      include: attemptWithResponsesInclude,
    });
  },

  submitAttempt(
    attemptId: string,
    score: number,
    responses: { questionId: string; selectedOptionId: string; isCorrect: boolean }[],
    activity: { userId: string; activityDate: Date },
  ) {
    return prisma.$transaction(async (tx) => {
      await tx.quizResponse.createMany({
        data: responses.map((response) => ({ quizAttemptId: attemptId, ...response })),
      });
      const attempt = await tx.quizAttempt.update({
        where: { id: attemptId },
        data: { score, submittedAt: new Date() },
      });
      await recordCompletedActivity(tx, {
        userId: activity.userId,
        activityType: "QUIZ_COMPLETED",
        referenceId: attemptId,
        activityDate: activity.activityDate,
        completedAt: attempt.submittedAt ?? new Date(),
      });
      return tx.quizAttempt.findUniqueOrThrow({
        where: { id: attemptId },
        include: attemptWithResponsesInclude,
      });
    });
  },

  async listAttemptsForInsight(userId: string, insightId: string, pagination: Pagination) {
    const where = { userId, insightId, submittedAt: { not: null } };
    const [items, total] = await Promise.all([
      prisma.quizAttempt.findMany({
        where,
        orderBy: { startedAt: "desc" },
        skip: pagination.skip,
        take: pagination.take,
        select: attemptSummarySelect,
      }),
      prisma.quizAttempt.count({ where }),
    ]);
    return { items, total };
  },
};
