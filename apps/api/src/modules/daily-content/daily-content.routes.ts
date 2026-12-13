import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { dailyContentController } from "./daily-content.controller";

export const dailyContentRouter = Router();

dailyContentRouter.get("/today", authenticate, dailyContentController.today);
