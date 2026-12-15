import type { Request } from "express";
import { AppError } from "../errors/app-error";

/** Returns the authenticated user's id or rejects the request. */
export function currentUserId(req: Request): string {
  const userId = req.user?.id;
  if (!userId) {
    throw new AppError(401, "UNAUTHORIZED", "Authentication is required");
  }
  return userId;
}
