import type { ContentStatus, Prisma } from "@prisma/client";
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

export interface DailyContentUpsert {
  contentDate: Date;
  timezonePolicy: string;
  status: ContentStatus;
  challengeId?: string | null;
  insightId?: string | null;
  publishedAt?: Date | null;
}

export const dailyContentRepository = {
  findPublishedByDate(contentDate: Date): Promise<DailyContentPayload | null> {
    return prisma.dailyContent.findFirst({
      where: { contentDate, status: "PUBLISHED" },
      include: dailyContentInclude,
    });
  },

  findByDate(contentDate: Date): Promise<DailyContentPayload | null> {
    return prisma.dailyContent.findUnique({
      where: { contentDate },
      include: dailyContentInclude,
    });
  },

  /**
   * Creates or updates the row for one content date. `contentDate` is unique, so
   * a retried or concurrent job can never create a duplicate day.
   */
  upsert(input: DailyContentUpsert): Promise<DailyContentPayload> {
    const { contentDate, ...data } = input;
    return prisma.dailyContent.upsert({
      where: { contentDate },
      update: data,
      create: { contentDate, ...data },
      include: dailyContentInclude,
    });
  },
};
