import type { UserRole } from "@prisma/client";
import { env } from "../../config/env";
import { AppError } from "../../shared/errors/app-error";
import { toPublicUser } from "../../shared/types/user";
import { hashPassword, verifyPassword } from "../../shared/utils/password";
import {
  createAccessToken,
  createRefreshToken,
  hashToken,
  verifyRefreshToken,
} from "../../shared/utils/token";
import type { LoginInput, RegisterInput } from "./auth.schema";
import { authRepository } from "./auth.repository";

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: "Bearer";
  expiresIn: string;
}

async function issueTokens(user: { id: string; role: UserRole }): Promise<AuthTokens> {
  const accessToken = createAccessToken(user);
  const refresh = createRefreshToken(user.id);

  await authRepository.createRefreshToken({
    id: refresh.id,
    userId: user.id,
    tokenHash: refresh.tokenHash,
    expiresAt: refresh.expiresAt,
  });

  return {
    accessToken,
    refreshToken: refresh.token,
    tokenType: "Bearer",
    expiresIn: env.ACCESS_TOKEN_TTL,
  };
}

export const authService = {
  async register(input: RegisterInput) {
    const existing = await authRepository.findUserByEmail(input.email);
    if (existing) {
      throw new AppError(409, "EMAIL_IN_USE", "An account with this email already exists");
    }

    const passwordHash = await hashPassword(input.password);
    const user = await authRepository.createUser({
      email: input.email,
      passwordHash,
      displayName: input.displayName,
    });

    return { user: toPublicUser(user), tokens: await issueTokens(user) };
  },

  async login(input: LoginInput) {
    const user = await authRepository.findUserByEmail(input.email);
    if (!user || !(await verifyPassword(user.passwordHash, input.password))) {
      throw new AppError(401, "INVALID_CREDENTIALS", "Invalid email or password");
    }

    return { user: toPublicUser(user), tokens: await issueTokens(user) };
  },

  async refresh(rawToken: string) {
    const payload = verifyRefreshToken(rawToken);
    const stored = await authRepository.findRefreshTokenById(payload.jti);

    if (
      !stored ||
      stored.userId !== payload.sub ||
      stored.revokedAt !== null ||
      stored.expiresAt.getTime() <= Date.now() ||
      stored.tokenHash !== hashToken(rawToken)
    ) {
      throw new AppError(401, "UNAUTHORIZED", "Refresh token is no longer valid");
    }

    // Rotation: the presented token can be used exactly once.
    if (!(await authRepository.revokeRefreshToken(stored.id))) {
      throw new AppError(401, "UNAUTHORIZED", "Refresh token is no longer valid");
    }

    const user = await authRepository.findUserById(stored.userId);
    if (!user) {
      throw new AppError(401, "UNAUTHORIZED", "Refresh token is no longer valid");
    }

    return { user: toPublicUser(user), tokens: await issueTokens(user) };
  },

  async logout(rawToken: string): Promise<void> {
    const payload = verifyRefreshToken(rawToken);
    await authRepository.revokeRefreshToken(payload.jti);
  },

  async me(userId: string) {
    const user = await authRepository.findUserById(userId);
    if (!user) {
      throw new AppError(404, "NOT_FOUND", "User not found");
    }
    return toPublicUser(user);
  },
};
