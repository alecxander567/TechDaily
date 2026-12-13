import { prisma } from "../../database/prisma";

const userInclude = {
  preferences: { include: { preferredLanguage: true } },
} as const;

export const usersRepository = {
  findById(id: string) {
    return prisma.user.findUnique({ where: { id }, include: userInclude });
  },

  updateProfile(id: string, data: { displayName: string }) {
    return prisma.user.update({ where: { id }, data, include: userInclude });
  },
};
