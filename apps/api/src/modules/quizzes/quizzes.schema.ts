import { z } from "zod";

export const submitQuizAttemptSchema = z.object({
  responses: z
    .array(
      z.object({
        questionId: z.string().min(1),
        selectedOptionId: z.string().min(1),
      }),
    )
    .min(1)
    .max(10),
});

export type SubmitQuizAttemptInput = z.infer<typeof submitQuizAttemptSchema>;
