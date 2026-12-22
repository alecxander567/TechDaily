import { z } from "zod";
import {
  INSIGHT_CATEGORIES,
  INSIGHT_CATEGORY_SLUGS,
  type InsightCategorySlug,
} from "./insight-categories";

const categorySlugSchema = z.enum(
  INSIGHT_CATEGORY_SLUGS as [InsightCategorySlug, ...InsightCategorySlug[]],
);

/**
 * Shape the AI must return for a daily insight. Length limits keep the lesson
 * readable on a phone and reject truncated or runaway completions.
 */
export const generatedInsightSchema = z.object({
  title: z.string().trim().min(8).max(100),
  categorySlug: categorySlugSchema,
  introduction: z.string().trim().min(40).max(320),
  body: z.string().trim().min(200).max(3000),
  practicalExample: z.string().trim().min(20).max(1200),
  realWorldApplication: z.string().trim().min(20).max(800),
  keyTakeaway: z.string().trim().min(10).max(300),
});

export type GeneratedInsight = z.infer<typeof generatedInsightSchema>;

export class InsightGenerationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "InsightGenerationError";
  }
}

export interface InsightPromptContext {
  contentDate: string;
  recentTitles: string[];
  recentCategories?: string[];
}

/** Prompt for one practical, self-contained daily insight in a strict JSON shape. */
export function buildInsightPrompt(context: InsightPromptContext): {
  system: string;
  user: string;
} {
  const system = [
    "You write one short daily technology insight for a mobile learning app.",
    "The reader is a developer who wants a practical, accurate explanation they can apply today.",
    "Return JSON only, with this exact shape:",
    '{"title":"...","categorySlug":"...","introduction":"...","body":"...","practicalExample":"...","realWorldApplication":"...","keyTakeaway":"..."}',
    "Rules:",
    `- categorySlug must be one of: ${INSIGHT_CATEGORY_SLUGS.join(", ")}.`,
    "- What each category covers:",
    ...Object.entries(INSIGHT_CATEGORIES).map(
      ([slug, category]) => `  - ${slug} (${category.name}): ${category.description}`,
    ),
    "- Pick the category that best fits the topic, but rotate across categories: do not reuse a recently covered category when another one fits.",
    "- title: at most 100 characters, plain text, no markdown.",
    "- introduction: 1-3 sentences framing why the topic matters.",
    "- body: 2-4 short paragraphs separated by \\n\\n, explaining the concept clearly.",
    "- practicalExample: a short code snippet or a concrete worked scenario.",
    "- realWorldApplication: where this appears in real products or systems.",
    "- keyTakeaway: one memorable sentence.",
    "- Do not invent statistics, benchmarks, or citations.",
    "- Avoid repeating recently covered topics.",
    "- Do not use markdown fences and add no text outside the JSON object.",
  ].join("\n");

  const user = [
    `Date: ${context.contentDate}`,
    context.recentTitles.length > 0
      ? `Recently covered titles (avoid these topics): ${context.recentTitles.join("; ")}`
      : "",
    context.recentCategories && context.recentCategories.length > 0
      ? `Recently covered categories (prefer a different one): ${[
          ...new Set(context.recentCategories),
        ].join(", ")}`
      : "",
    "Pick one useful topic a developer can apply today and write the insight now.",
  ]
    .filter(Boolean)
    .join("\n\n");

  return { system, user };
}

/** Extracts and validates the JSON object from a raw model response. */
export function parseGeneratedInsight(raw: string): GeneratedInsight {
  const start = raw.indexOf("{");
  const end = raw.lastIndexOf("}");
  if (start === -1 || end <= start) {
    throw new InsightGenerationError("AI response did not contain a JSON object");
  }

  let json: unknown;
  try {
    json = JSON.parse(raw.slice(start, end + 1));
  } catch {
    throw new InsightGenerationError("AI response was not valid JSON");
  }

  const parsed = generatedInsightSchema.safeParse(json);
  if (!parsed.success) {
    const reasons = parsed.error.issues.map((issue) => issue.message).join("; ");
    throw new InsightGenerationError(`AI insight failed validation: ${reasons}`);
  }

  return parsed.data;
}
