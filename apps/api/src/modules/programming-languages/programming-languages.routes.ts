import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { programmingLanguagesController } from "./programming-languages.controller";

export const programmingLanguagesRouter = Router();

programmingLanguagesRouter.get("/", authenticate, programmingLanguagesController.list);
