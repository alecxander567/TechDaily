import type { Request, Response } from "express";
import { parsePagination } from "../../shared/utils/pagination";
import { currentUserId } from "../../shared/utils/request";
import type { CreateBookmarkInput } from "./bookmarks.schema";
import { bookmarksService } from "./bookmarks.service";

export const bookmarksController = {
  async list(req: Request, res: Response): Promise<void> {
    const result = await bookmarksService.list(currentUserId(req), parsePagination(req.query));
    res.status(200).json(result);
  },

  async add(req: Request, res: Response): Promise<void> {
    const { bookmark, created } = await bookmarksService.add(
      currentUserId(req),
      req.body as CreateBookmarkInput,
    );
    res.status(created ? 201 : 200).json({ bookmark });
  },

  async remove(req: Request, res: Response): Promise<void> {
    await bookmarksService.remove(currentUserId(req), req.params.bookmarkId as string);
    res.status(204).end();
  },
};
