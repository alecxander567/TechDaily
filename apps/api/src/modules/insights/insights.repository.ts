import { prisma } from "../../database/prisma";
import { insightSummaryInclude } from "../../shared/types/insight";
import type { Pagination } from "../../shared/utils/pagination";

const publishedWhere = { status: "PUBLISHED" } as const;

function publishedListWhere(categorySlug?: string) {
  return {
    ...publishedWhere,
    ...(categorySlug ? { category: { slug: categorySlug } } : {}),
  };
}

export const insightsRepository = {
  async listPublished(pagination: Pagination, categorySlug: string | undefined, userId: string) {
    const where = publishedListWhere(categorySlug);
    const [items, total] = await Promise.all([
      prisma.techInsight.findMany({
        where,
        orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
        skip: pagination.skip,
        take: pagination.take,
        include: {
          ...insightSummaryInclude,
          // Only the current user's submitted quiz matters for the list badge.
          quizAttempts: {
            where: { userId, submittedAt: { not: null } },
            select: { id: true },
            take: 1,
          },
        },
      }),
      prisma.techInsight.count({ where }),
    ]);
    return { items, total };
  },

  findPublishedById(id: string) {
    return prisma.techInsight.findFirst({
      where: { id, ...publishedWhere },
      include: insightSummaryInclude,
    });
  },

  /** Most recent published insight, used when today's generation fails. */
  findLatestPublished() {
    return prisma.techInsight.findFirst({
      where: publishedWhere,
      orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
      include: insightSummaryInclude,
    });
  },

  listCategoriesWithPublishedCount() {
    return prisma.techCategory.findMany({
      orderBy: { name: "asc" },
      include: {
        _count: { select: { insights: { where: publishedWhere } } },
      },
    });
  },

  findBySourceKey(sourceKey: string) {
    return prisma.techInsight.findUnique({
      where: { sourceKey },
      include: insightSummaryInclude,
    });
  },

  upsertCategory(slug: string, name: string, description: string | null) {
    return prisma.techCategory.upsert({
      where: { slug },
      update: {},
      create: { slug, name, description },
    });
  },

  /** Recent titles and categories are fed to the AI prompt to avoid repetition. */
  listRecentCoverage(limit: number) {
    return prisma.techInsight.findMany({
      orderBy: { createdAt: "desc" },
      take: limit,
      select: { title: true, category: { select: { slug: true } } },
    });
  },

  createGenerated(data: {
    title: string;
    categoryId: string;
    introduction: string;
    body: string;
    practicalExample: string;
    realWorldApplication: string;
    keyTakeaway: string;
    estimatedReadMinutes: number;
    sourceKey: string;
    sourceUrl?: string | null;
  }) {
    return prisma.techInsight.upsert({
      where: { sourceKey: data.sourceKey },
      update: {},
      create: {
        title: data.title,
        categoryId: data.categoryId,
        introduction: data.introduction,
        body: data.body,
        practicalExample: data.practicalExample,
        realWorldApplication: data.realWorldApplication,
        keyTakeaway: data.keyTakeaway,
        estimatedReadMinutes: data.estimatedReadMinutes,
        status: "PUBLISHED",
        publishedAt: new Date(),
        sourceKey: data.sourceKey,
        sourceUrl: data.sourceUrl ?? null,
      },
      include: insightSummaryInclude,
    });
  },
};
