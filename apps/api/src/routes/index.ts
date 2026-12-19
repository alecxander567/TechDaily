import { Router } from "express";
import { authRouter } from "../modules/auth/auth.routes";
import { bookmarksRouter } from "../modules/bookmarks/bookmarks.routes";
import { challengesRouter } from "../modules/challenges/challenges.routes";
import { codeExecutionRouter } from "../modules/code-execution/code-execution.routes";
import { dailyContentRouter } from "../modules/daily-content/daily-content.routes";
import { insightsRouter } from "../modules/insights/insights.routes";
import { newsRouter } from "../modules/news/news.routes";
import { preferencesRouter } from "../modules/preferences/preferences.routes";
import { programmingLanguagesRouter } from "../modules/programming-languages/programming-languages.routes";
import { progressRouter } from "../modules/progress/progress.routes";
import { insightQuizRouter, quizAttemptsRouter } from "../modules/quizzes/quizzes.routes";
import { usersRouter } from "../modules/users/users.routes";

// Feature routers (auth, users, challenges, insights, quizzes, progress,
// bookmarks, admin) are registered here as they are implemented.
export const apiRouter = Router();

apiRouter.use("/auth", authRouter);
apiRouter.use("/users/me/preferences", preferencesRouter);
apiRouter.use("/users", usersRouter);
apiRouter.use("/programming-languages", programmingLanguagesRouter);
apiRouter.use("/challenges", challengesRouter);
apiRouter.use("/code-execution", codeExecutionRouter);
apiRouter.use("/insights", insightsRouter);
apiRouter.use("/insights", insightQuizRouter);
apiRouter.use("/quiz-attempts", quizAttemptsRouter);
apiRouter.use("/progress", progressRouter);
apiRouter.use("/bookmarks", bookmarksRouter);
apiRouter.use("/news", newsRouter);
apiRouter.use("/daily-content", dailyContentRouter);
