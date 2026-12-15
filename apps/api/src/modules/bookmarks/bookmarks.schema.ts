import { z } from "zod";

/** Only insights are bookmarkable in the MVP. */
export const bookmarkTargetTypeSchema = z.enum(["INSIGHT"]);

export const createBookmarkSchema = z.object({
  targetType: bookmarkTargetTypeSchema,
  targetId: z.uuid(),
});

export type CreateBookmarkInput = z.infer<typeof createBookmarkSchema>;
