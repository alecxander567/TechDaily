import type { Prisma } from "@prisma/client";

export const insightCategorySelect = {
  id: true,
  name: true,
  slug: true,
} satisfies Prisma.TechCategorySelect;

export const insightSummaryInclude = {
  category: { select: insightCategorySelect },
} satisfies Prisma.TechInsightInclude;

export type InsightSummaryPayload = Prisma.TechInsightGetPayload<{
  include: typeof insightSummaryInclude;
}>;

export type InsightDetailPayload = InsightSummaryPayload;

export type CategoryPayload = Prisma.TechCategoryGetPayload<{
  include: { _count: { select: { insights: true } } };
}>;

export function toPublicCategory(category: { id: string; name: string; slug: string }) {
  return { id: category.id, name: category.name, slug: category.slug };
}

export function toInsightSummary(insight: InsightSummaryPayload) {
  return {
    id: insight.id,
    title: insight.title,
    category: toPublicCategory(insight.category),
    introduction: insight.introduction,
    estimatedReadMinutes: insight.estimatedReadMinutes,
    publishedAt: insight.publishedAt,
    sourceUrl: insight.sourceUrl,
  };
}

/**
 * Full lesson payload. Every body section is returned because an insight is
 * meant to be read in one screen; quiz questions and answer keys are separate.
 */
export function toInsightDetail(insight: InsightDetailPayload) {
  return {
    id: insight.id,
    title: insight.title,
    category: toPublicCategory(insight.category),
    introduction: insight.introduction,
    body: insight.body,
    practicalExample: insight.practicalExample,
    realWorldApplication: insight.realWorldApplication,
    keyTakeaway: insight.keyTakeaway,
    estimatedReadMinutes: insight.estimatedReadMinutes,
    publishedAt: insight.publishedAt,
    sourceUrl: insight.sourceUrl,
  };
}

export function toCategoryWithCount(category: CategoryPayload) {
  return {
    ...toPublicCategory(category),
    insightsCount: category._count.insights,
  };
}
