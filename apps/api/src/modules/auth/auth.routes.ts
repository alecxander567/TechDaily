import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { authRateLimiter } from "../../middleware/rate-limit";
import { validateBody } from "../../middleware/validate";
import { authController } from "./auth.controller";
import { loginSchema, logoutSchema, refreshTokenSchema, registerSchema } from "./auth.schema";

export const authRouter = Router();

authRouter.post(
  "/register",
  authRateLimiter,
  validateBody(registerSchema),
  authController.register,
);
authRouter.post("/login", authRateLimiter, validateBody(loginSchema), authController.login);
authRouter.post(
  "/refresh",
  authRateLimiter,
  validateBody(refreshTokenSchema),
  authController.refresh,
);
authRouter.post("/logout", validateBody(logoutSchema), authController.logout);
authRouter.get("/me", authenticate, authController.me);
