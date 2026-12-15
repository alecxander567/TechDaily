import { z } from "zod";

export const insightListQuerySchema = z.object({
  category: z.string().trim().min(1).max(100).optional(),
});

export type InsightListQuery = z.infer<typeof insightListQuerySchema>;
