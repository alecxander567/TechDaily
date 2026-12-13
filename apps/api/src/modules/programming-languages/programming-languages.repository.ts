import { prisma } from "../../database/prisma";

export const programmingLanguagesRepository = {
  listActive() {
    return prisma.programmingLanguage.findMany({
      where: { isActive: true },
      orderBy: { name: "asc" },
    });
  },

  findActiveById(id: string) {
    return prisma.programmingLanguage.findFirst({ where: { id, isActive: true } });
  },
};
