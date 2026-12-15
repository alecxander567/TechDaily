import { prisma } from "../../database/prisma";
import { bookmarkInclude } from "../../shared/types/bookmark";
import type { Pagination } from "../../shared/utils/pagination";

export const bookmarksRepository = {
  async list(userId: string, pagination: Pagination) {
    const where = { userId };
    const [items, total] = await Promise.all([
      prisma.bookmark.findMany({
        where,
        orderBy: { createdAt: "desc" },
        skip: pagination.skip,
        take: pagination.take,
        include: bookmarkInclude,
      }),
      prisma.bookmark.count({ where }),
    ]);
    return { items, total };
  },

  findByUserAndInsight(userId: string, insightId: string) {
    return prisma.bookmark.findUnique({
      where: { userId_insightId: { userId, insightId } },
      include: bookmarkInclude,
    });
  },

  findById(id: string) {
    return prisma.bookmark.findUnique({ where: { id }, include: bookmarkInclude });
  },

  create(userId: string, insightId: string) {
    return prisma.bookmark.create({
      data: { userId, insightId },
      include: bookmarkInclude,
    });
  },

  delete(id: string) {
    return prisma.bookmark.delete({ where: { id } });
  },
};
