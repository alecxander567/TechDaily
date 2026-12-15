import { prisma } from "../../database/prisma";
import { insightSummaryInclude } from "../../shared/types/insight";
import type { Pagination } from "../../shared/utils/pagination";
import type { InsightDraft } from "./insight-builder";

const publishedWhere = { status: "PUBLISHED" } as const;

function publishedListWhere(categorySlug?: string) {
  return {
    ...publishedWhere,
    ...(categorySlug ? { category: { slug: categorySlug } } : {}),
  };
}

export const insightsRepository = {
  async listPublished(pagination: Pagination, categorySlug?: string) {
    const where = publishedListWhere(categorySlug);
    const [items, total] = await Promise.all([
      prisma.techInsight.findMany({
        where,
        orderBy: [{ publishedAt: "desc" }, { createdAt: "desc" }],
        skip: pagination.skip,
        take: pagination.take,
        include: insightSummaryInclude,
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

  createGenerated(data: InsightDraft & { categoryId: string; sourceKey: string }) {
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
      },
      include: insightSummaryInclude,
    });
  },
};
