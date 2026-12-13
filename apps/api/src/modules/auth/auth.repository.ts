import { prisma } from "../../database/prisma";

const userInclude = {
  preferences: { include: { preferredLanguage: true } },
} as const;

export const authRepository = {
  findUserByEmail(email: string) {
    return prisma.user.findUnique({ where: { email }, include: userInclude });
  },

  findUserById(id: string) {
    return prisma.user.findUnique({ where: { id }, include: userInclude });
  },

  createUser(data: { email: string; passwordHash: string; displayName: string }) {
    return prisma.user.create({
      data: { ...data, preferences: { create: {} } },
      include: userInclude,
    });
  },

  createRefreshToken(data: { id: string; userId: string; tokenHash: string; expiresAt: Date }) {
    return prisma.refreshToken.create({ data });
  },

  findRefreshTokenById(id: string) {
    return prisma.refreshToken.findUnique({ where: { id } });
  },

  /** Revokes a token atomically. Returns false when it was already revoked. */
  async revokeRefreshToken(id: string): Promise<boolean> {
    const result = await prisma.refreshToken.updateMany({
      where: { id, revokedAt: null },
      data: { revokedAt: new Date() },
    });
    return result.count > 0;
  },
};
