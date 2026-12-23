import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { aiRateLimiter } from "../../middleware/rate-limit";
import { validateBody, validateQuery } from "../../middleware/validate";
import { challengesController } from "./challenges.controller";
import {
  completeChallengeSchema,
  reviewAttemptSchema,
  saveAttemptSchema,
  solutionQuerySchema,
} from "./challenges.schema";

export const challengesRouter = Router();

challengesRouter.use(authenticate);

// Register the fixed paths before /:challengeId so they are not captured as ids.
challengesRouter.get("/attempts", challengesController.myAttempts);
challengesRouter.post("/today/generate", aiRateLimiter, challengesController.generateToday);
challengesRouter.get("/", challengesController.list);

challengesRouter.get("/:challengeId", challengesController.detail);
challengesRouter.get("/:challengeId/hints", challengesController.hints);
challengesRouter.get(
  "/:challengeId/solution",
  validateQuery(solutionQuerySchema),
  challengesController.solution,
);
challengesRouter.get("/:challengeId/attempt", challengesController.attempts);
challengesRouter.put(
  "/:challengeId/attempt",
  validateBody(saveAttemptSchema),
  challengesController.saveAttempt,
);
challengesRouter.post(
  "/:challengeId/complete",
  validateBody(completeChallengeSchema),
  challengesController.complete,
);
challengesRouter.post(
  "/:challengeId/review",
  aiRateLimiter,
  validateBody(reviewAttemptSchema),
  challengesController.review,
);
