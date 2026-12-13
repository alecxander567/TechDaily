import type { Request, Response } from "express";
import { AppError } from "../../shared/errors/app-error";
import { authService } from "./auth.service";

function currentUserId(req: Request): string {
  const userId = req.user?.id;
  if (!userId) {
    throw new AppError(401, "UNAUTHORIZED", "Authentication is required");
  }
  return userId;
}

export const authController = {
  async register(req: Request, res: Response): Promise<void> {
    const result = await authService.register(req.body);
    res.status(201).json(result);
  },

  async login(req: Request, res: Response): Promise<void> {
    const result = await authService.login(req.body);
    res.status(200).json(result);
  },

  async refresh(req: Request, res: Response): Promise<void> {
    const result = await authService.refresh(req.body.refreshToken as string);
    res.status(200).json(result);
  },

  async logout(req: Request, res: Response): Promise<void> {
    await authService.logout(req.body.refreshToken as string);
    res.status(204).send();
  },

  async me(req: Request, res: Response): Promise<void> {
    const user = await authService.me(currentUserId(req));
    res.status(200).json({ user });
  },
};
