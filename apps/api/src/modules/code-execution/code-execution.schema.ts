import { z } from "zod";

const MAX_CODE_LENGTH = 20_000;
const MAX_STDIN_LENGTH = 2_000;

export const executeCodeSchema = z.object({
  languageId: z.uuid(),
  // Do not trim: leading whitespace is significant in code.
  code: z
    .string()
    .min(1)
    .max(MAX_CODE_LENGTH)
    .refine((value) => value.trim().length > 0, "Code must not be blank"),
  stdin: z.string().max(MAX_STDIN_LENGTH).optional(),
});

export type ExecuteCodeInput = z.infer<typeof executeCodeSchema>;
