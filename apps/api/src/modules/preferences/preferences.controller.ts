import type { Request, Response } from "express";
import { AppError } from "../../shared/errors/app-error";
import { preferencesService } from "./preferences.service";

function currentUserId(req: Request): string {
  const userId = req.user?.id;
  if (!userId) {
    throw new AppError(401, "UNAUTHORIZED", "Authentication is required");
  }
  return userId;
}

export const preferencesController = {
  async get(req: Request, res: Response): Promise<void> {
    const preferences = await preferencesService.get(currentUserId(req));
    res.status(200).json({ preferences });
  },

  async update(req: Request, res: Response): Promise<void> {
    const preferences = await preferencesService.update(currentUserId(req), req.body);
    res.status(200).json({ preferences });
  },
};
