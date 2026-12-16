import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { validateBody } from "../../middleware/validate";
import { quizzesController } from "./quizzes.controller";
import { submitQuizAttemptSchema } from "./quizzes.schema";

/** Quiz delivery and attempt routes nested under an insight. */
export const insightQuizRouter = Router();
insightQuizRouter.use(authenticate);
insightQuizRouter.get("/:insightId/quiz", quizzesController.getQuiz);
insightQuizRouter.get("/:insightId/quiz-attempts", quizzesController.listAttempts);
insightQuizRouter.post("/:insightId/quiz-attempts", quizzesController.startAttempt);

/** Submission and result retrieval for an existing attempt. */
export const quizAttemptsRouter = Router();
quizAttemptsRouter.use(authenticate);
quizAttemptsRouter.get("/:attemptId", quizzesController.getAttempt);
quizAttemptsRouter.post(
  "/:attemptId/submit",
  validateBody(submitQuizAttemptSchema),
  quizzesController.submitAttempt,
);
