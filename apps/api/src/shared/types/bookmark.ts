import type { Prisma } from "@prisma/client";
import { insightSummaryInclude, toInsightSummary } from "./insight";

/** Only insights can be bookmarked in the MVP; the wire format stays generic. */
export const BOOKMARK_TARGET_INSIGHT = "INSIGHT" as const;

export const bookmarkInclude = {
  insight: { include: insightSummaryInclude },
} satisfies Prisma.BookmarkInclude;

export type BookmarkPayload = Prisma.BookmarkGetPayload<{
  include: typeof bookmarkInclude;
}>;

export function toPublicBookmark(bookmark: BookmarkPayload) {
  return {
    id: bookmark.id,
    targetType: BOOKMARK_TARGET_INSIGHT,
    targetId: bookmark.insightId,
    createdAt: bookmark.createdAt,
    insight: toInsightSummary(bookmark.insight),
  };
}
