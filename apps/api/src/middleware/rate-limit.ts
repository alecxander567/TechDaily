import { rateLimit } from "express-rate-limit";
import { env } from "../config/env";

/**
 * Limits authentication attempts. Skipped in tests so the suite is not
 * throttled by its own rapid requests.
 */
export const authRateLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 100,
  standardHeaders: "draft-7",
  legacyHeaders: false,
  skip: () => env.NODE_ENV === "test",
  message: {
    error: { code: "RATE_LIMITED", message: "Too many requests. Try again later." },
  },
});

/** Limits endpoints that spend AI-provider tokens, such as solution review. */
export const aiRateLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 30,
  standardHeaders: "draft-7",
  legacyHeaders: false,
  skip: () => env.NODE_ENV === "test",
  message: {
    error: { code: "RATE_LIMITED", message: "Too many requests. Try again later." },
  },
});

/** Limits sandbox executions, which are the most expensive external calls. */
export const codeExecutionRateLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 30,
  standardHeaders: "draft-7",
  legacyHeaders: false,
  skip: () => env.NODE_ENV === "test",
  message: {
    error: { code: "RATE_LIMITED", message: "Too many code runs. Try again later." },
  },
});
