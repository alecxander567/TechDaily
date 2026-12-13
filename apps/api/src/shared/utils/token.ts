import { createHash, randomUUID } from "node:crypto";
import jwt, { type SignOptions } from "jsonwebtoken";
import type { UserRole } from "@prisma/client";
import { env } from "../../config/env";
import { AppError } from "../errors/app-error";

export interface AccessTokenPayload {
  sub: string;
  role: UserRole;
  type: "access";
}

export interface RefreshTokenPayload {
  sub: string;
  jti: string;
  type: "refresh";
}

function accessSecret(): string {
  if (!env.JWT_ACCESS_SECRET) {
    throw new AppError(500, "CONFIGURATION_ERROR", "JWT_ACCESS_SECRET is not configured");
  }
  return env.JWT_ACCESS_SECRET;
}

function refreshSecret(): string {
  if (!env.JWT_REFRESH_SECRET) {
    throw new AppError(500, "CONFIGURATION_ERROR", "JWT_REFRESH_SECRET is not configured");
  }
  return env.JWT_REFRESH_SECRET;
}

function signOptions(ttl: string): SignOptions {
  return { expiresIn: ttl as SignOptions["expiresIn"] };
}

export function hashToken(token: string): string {
  return createHash("sha256").update(token).digest("hex");
}

export function createAccessToken(user: { id: string; role: UserRole }): string {
  return jwt.sign(
    { sub: user.id, role: user.role, type: "access" },
    accessSecret(),
    signOptions(env.ACCESS_TOKEN_TTL),
  );
}

export function verifyAccessToken(token: string): AccessTokenPayload {
  try {
    const payload = jwt.verify(token, accessSecret());
    if (
      typeof payload === "string" ||
      payload.type !== "access" ||
      typeof payload.sub !== "string" ||
      (payload.role !== "USER" && payload.role !== "ADMIN")
    ) {
      throw new Error("Unexpected access token payload");
    }
    return { sub: payload.sub, role: payload.role, type: "access" };
  } catch {
    throw new AppError(401, "UNAUTHORIZED", "Invalid or expired access token");
  }
}

export interface IssuedRefreshToken {
  /** Identifier stored as the refresh-token row id (the JWT `jti`). */
  id: string;
  token: string;
  tokenHash: string;
  expiresAt: Date;
}

export function createRefreshToken(userId: string): IssuedRefreshToken {
  const jti = randomUUID();
  const token = jwt.sign(
    { sub: userId, jti, type: "refresh" },
    refreshSecret(),
    signOptions(env.REFRESH_TOKEN_TTL),
  );

  const decoded = jwt.decode(token);
  const exp = typeof decoded === "object" && decoded !== null ? decoded.exp : undefined;
  if (!exp) {
    throw new AppError(500, "TOKEN_ERROR", "Could not determine refresh token expiry");
  }

  return { id: jti, token, tokenHash: hashToken(token), expiresAt: new Date(exp * 1000) };
}

export function verifyRefreshToken(token: string): RefreshTokenPayload {
  try {
    const payload = jwt.verify(token, refreshSecret());
    if (
      typeof payload === "string" ||
      payload.type !== "refresh" ||
      typeof payload.sub !== "string" ||
      typeof payload.jti !== "string"
    ) {
      throw new Error("Unexpected refresh token payload");
    }
    return { sub: payload.sub, jti: payload.jti, type: "refresh" };
  } catch {
    throw new AppError(401, "UNAUTHORIZED", "Invalid or expired refresh token");
  }
}
