import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { progressController } from "./progress.controller";

/** Personal learning progress, always scoped to the authenticated user. */
export const progressRouter = Router();
progressRouter.use(authenticate);
progressRouter.get("/overview", progressController.overview);
progressRouter.get("/history", progressController.history);
progressRouter.get("/streak", progressController.streak);
