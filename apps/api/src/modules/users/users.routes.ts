import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { validateBody } from "../../middleware/validate";
import { usersController } from "./users.controller";
import { updateProfileSchema } from "./users.schema";

export const usersRouter = Router();

usersRouter.get("/me", authenticate, usersController.getMe);
usersRouter.patch("/me", authenticate, validateBody(updateProfileSchema), usersController.updateMe);
