import { z } from "zod";

export const updatePreferencesSchema = z.object({
  experienceLevel: z.enum(["BEGINNER", "INTERMEDIATE", "ADVANCED"]).optional(),
  preferredLanguageId: z.uuid().nullable().optional(),
  challengeDifficulty: z.enum(["EASY", "MEDIUM", "HARD"]).optional(),
  reminderEnabled: z.boolean().optional(),
  reminderTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/, "Expected HH:MM (24-hour)")
    .nullable()
    .optional(),
  timezone: z.string().min(1).max(64).optional(),
});

export type UpdatePreferencesInput = z.infer<typeof updatePreferencesSchema>;
