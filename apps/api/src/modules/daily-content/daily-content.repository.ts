import type { Prisma } from "@prisma/client";
import { prisma } from "../../database/prisma";
import { challengeDetailInclude } from "../../shared/types/challenge";
import { insightSummaryInclude } from "../../shared/types/insight";

const dailyContentInclude = {
  challenge: { include: challengeDetailInclude },
  insight: { include: insightSummaryInclude },
} satisfies Prisma.DailyContentInclude;

export type DailyContentPayload = Prisma.DailyContentGetPayload<{
  include: typeof dailyContentInclude;
}>;

export const dailyContentRepository = {
  findPublishedByDate(contentDate: Date): Promise<DailyContentPayload | null> {
    return prisma.dailyContent.findFirst({
      where: { contentDate, status: "PUBLISHED" },
      include: dailyContentInclude,
    });
  },
};
