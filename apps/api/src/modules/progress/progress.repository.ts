import { prisma } from "../../database/prisma";
import type { Pagination } from "../../shared/utils/pagination";

export interface DateRange {
  gte: Date;
  lte: Date;
}

export const progressRepository = {
  /** Distinct activity dates, ascending, used for streak calculation. */
  async distinctActivityDates(userId: string): Promise<Date[]> {
    const rows = await prisma.dailyActivity.groupBy({
      by: ["activityDate"],
      where: { userId },
      orderBy: { activityDate: "asc" },
    });
    return rows.map((row) => row.activityDate);
  },

  /** Counts per activity type, optionally limited to a date range. */
  async countByType(userId: string, range?: DateRange): Promise<Record<string, number>> {
    const rows = await prisma.dailyActivity.groupBy({
      by: ["activityType"],
      where: { userId, ...(range ? { activityDate: range } : {}) },
      _count: { _all: true },
    });
    return Object.fromEntries(rows.map((row) => [row.activityType, row._count._all]));
  },

  /** Distinct active days inside a date range. */
  async activeDaysInRange(userId: string, range: DateRange): Promise<number> {
    const rows = await prisma.dailyActivity.groupBy({
      by: ["activityDate"],
      where: { userId, activityDate: range },
    });
    return rows.length;
  },

  async listActivities(userId: string, pagination: Pagination) {
    const [items, total] = await Promise.all([
      prisma.dailyActivity.findMany({
        where: { userId },
        orderBy: [{ completedAt: "desc" }, { id: "desc" }],
        skip: pagination.skip,
        take: pagination.take,
      }),
      prisma.dailyActivity.count({ where: { userId } }),
    ]);
    return { items, total };
  },

  /** Reference details for challenge activities, scoped to the owner. */
  findChallengeAttempts(userId: string, ids: string[]) {
    return prisma.userChallengeAttempt.findMany({
      where: { id: { in: ids }, userId },
      select: {
        id: true,
        challenge: { select: { title: true, difficulty: true, category: true } },
      },
    });
  },

  /** Reference details for quiz activities, scoped to the owner. */
  findQuizAttempts(userId: string, ids: string[]) {
    return prisma.quizAttempt.findMany({
      where: { id: { in: ids }, userId },
      select: {
        id: true,
        score: true,
        totalQuestions: true,
        insight: { select: { title: true } },
      },
    });
  },

  async quizScoreTotals(userId: string) {
    const result = await prisma.quizAttempt.aggregate({
      where: { userId, submittedAt: { not: null } },
      _sum: { score: true, totalQuestions: true },
      _count: { _all: true },
    });
    return {
      attempts: result._count._all,
      score: result._sum.score ?? 0,
      questions: result._sum.totalQuestions ?? 0,
    };
  },
};
