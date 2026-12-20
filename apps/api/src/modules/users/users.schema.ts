import { z } from "zod";

export const updateProfileSchema = z
  .object({
    displayName: z.string().trim().min(1, "Display name is required").max(80).optional(),
    preferredLanguageId: z.uuid().nullable().optional(),
  })
  .refine(
    (value) => value.displayName !== undefined || value.preferredLanguageId !== undefined,
    { message: "Provide displayName or preferredLanguageId" },
  );

export type UpdateProfileInput = z.infer<typeof updateProfileSchema>;
