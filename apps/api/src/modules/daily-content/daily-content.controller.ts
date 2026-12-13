import type { Request, Response } from "express";
import { dailyContentService } from "./daily-content.service";

export const dailyContentController = {
  async today(_req: Request, res: Response): Promise<void> {
    const dailyContent = await dailyContentService.today();
    res.status(200).json({ dailyContent });
  },
};
