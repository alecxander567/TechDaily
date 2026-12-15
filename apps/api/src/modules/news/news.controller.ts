import type { Request, Response } from "express";
import { newsService } from "./news.service";

export const newsController = {
  async today(_req: Request, res: Response): Promise<void> {
    const news = await newsService.today();
    res.status(200).json({ news });
  },
};
