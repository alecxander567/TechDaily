import type { Request, Response } from "express";
import { parsePagination } from "../../shared/utils/pagination";
import { currentUserId } from "../../shared/utils/request";
import { progressService } from "./progress.service";

export const progressController = {
  async overview(req: Request, res: Response): Promise<void> {
    const overview = await progressService.overview(currentUserId(req));
    res.status(200).json({ overview });
  },

  async history(req: Request, res: Response): Promise<void> {
    const result = await progressService.history(currentUserId(req), parsePagination(req.query));
    res.status(200).json(result);
  },

  async streak(req: Request, res: Response): Promise<void> {
    const streak = await progressService.streak(currentUserId(req));
    res.status(200).json({ streak });
  },
};
