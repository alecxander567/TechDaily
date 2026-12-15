import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { newsController } from "./news.controller";

export const newsRouter = Router();

newsRouter.use(authenticate);

newsRouter.get("/today", newsController.today);
