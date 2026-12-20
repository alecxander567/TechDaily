import type { Request, Response } from "express";
import { currentUserId } from "../../shared/utils/request";
import { dailyContentService } from "./daily-content.service";

export const dailyContentController = {
  async today(req: Request, res: Response): Promise<void> {
    const dailyContent = await dailyContentService.today(currentUserId(req));
    res.status(200).json({ dailyContent });
  },
};
