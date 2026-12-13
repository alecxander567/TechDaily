import { Router } from "express";
import { authRouter } from "../modules/auth/auth.routes";
import { preferencesRouter } from "../modules/preferences/preferences.routes";
import { programmingLanguagesRouter } from "../modules/programming-languages/programming-languages.routes";
import { usersRouter } from "../modules/users/users.routes";

// Feature routers (auth, users, challenges, insights, quizzes, progress,
// bookmarks, admin) are registered here as they are implemented.
export const apiRouter = Router();

apiRouter.use("/auth", authRouter);
apiRouter.use("/users/me/preferences", preferencesRouter);
apiRouter.use("/users", usersRouter);
apiRouter.use("/programming-languages", programmingLanguagesRouter);
