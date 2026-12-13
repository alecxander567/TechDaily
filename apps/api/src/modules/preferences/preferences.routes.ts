import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { validateBody } from "../../middleware/validate";
import { preferencesController } from "./preferences.controller";
import { updatePreferencesSchema } from "./preferences.schema";

export const preferencesRouter = Router();

preferencesRouter.get("/", authenticate, preferencesController.get);
preferencesRouter.put(
  "/",
  authenticate,
  validateBody(updatePreferencesSchema),
  preferencesController.update,
);
