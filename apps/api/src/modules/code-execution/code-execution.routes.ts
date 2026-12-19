import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { codeExecutionRateLimiter } from "../../middleware/rate-limit";
import { validateBody } from "../../middleware/validate";
import { codeExecutionController } from "./code-execution.controller";
import { executeCodeSchema } from "./code-execution.schema";

export const codeExecutionRouter = Router();

codeExecutionRouter.use(authenticate);

codeExecutionRouter.post(
  "/",
  codeExecutionRateLimiter,
  validateBody(executeCodeSchema),
  codeExecutionController.execute,
);
