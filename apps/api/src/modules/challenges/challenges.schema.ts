import { z } from "zod";

export const solutionQuerySchema = z.object({
  languageId: z.uuid().optional(),
});

export const saveAttemptSchema = z.object({
  languageId: z.uuid(),
  solutionText: z
    .string()
    .min(1, "Write a solution before saving")
    .max(50_000, "The solution is too long"),
});

export const completeChallengeSchema = z.object({
  languageId: z.uuid(),
});

export const reviewAttemptSchema = z.object({
  languageId: z.uuid(),
});

export type SaveAttemptInput = z.infer<typeof saveAttemptSchema>;
