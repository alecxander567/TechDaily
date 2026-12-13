import type { Request, Response } from "express";
import { AppError } from "../../shared/errors/app-error";
import { usersService } from "./users.service";

function currentUserId(req: Request): string {
  const userId = req.user?.id;
  if (!userId) {
    throw new AppError(401, "UNAUTHORIZED", "Authentication is required");
  }
  return userId;
}

export const usersController = {
  async getMe(req: Request, res: Response): Promise<void> {
    const user = await usersService.getMe(currentUserId(req));
    res.status(200).json({ user });
  },

  async updateMe(req: Request, res: Response): Promise<void> {
    const user = await usersService.updateMe(currentUserId(req), req.body);
    res.status(200).json({ user });
  },
};
