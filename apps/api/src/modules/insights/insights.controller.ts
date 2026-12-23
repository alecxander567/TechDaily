import type { Request, Response } from "express";
import { parsePagination } from "../../shared/utils/pagination";
import { currentUserId } from "../../shared/utils/request";
import type { InsightListQuery } from "./insights.schema";
import { insightsService } from "./insights.service";

export const insightsController = {
  async list(req: Request, res: Response): Promise<void> {
    const query = res.locals.query as InsightListQuery;
    const result = await insightsService.list(
      currentUserId(req),
      parsePagination(req.query),
      query.category,
    );
    res.status(200).json(result);
  },

  async categories(_req: Request, res: Response): Promise<void> {
    const categories = await insightsService.listCategories();
    res.status(200).json({ categories });
  },

  async detail(req: Request, res: Response): Promise<void> {
    const insight = await insightsService.getDetail(
      req.params.insightId as string,
      currentUserId(req),
    );
    res.status(200).json({ insight });
  },

  async generateToday(_req: Request, res: Response): Promise<void> {
    const insight = await insightsService.generateToday();
    res.status(200).json({ insight });
  },
};
