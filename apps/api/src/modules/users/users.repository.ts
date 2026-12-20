import { prisma } from "../../database/prisma";

export const usersRepository = {
  findById(id: string) {
    return prisma.user.findUnique({ where: { id } });
  },

  updateProfile(
    id: string,
    data: { displayName?: string; preferredLanguageId?: string | null },
  ) {
    return prisma.user.update({ where: { id }, data });
  },
};
