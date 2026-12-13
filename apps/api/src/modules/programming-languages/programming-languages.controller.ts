import type { Request, Response } from "express";
import { programmingLanguagesService } from "./programming-languages.service";

export const programmingLanguagesController = {
  async list(_req: Request, res: Response): Promise<void> {
    const languages = await programmingLanguagesService.list();
    res.status(200).json({ languages });
  },
};
