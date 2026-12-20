import cors from "cors";
import express from "express";
import helmet from "helmet";
import { env } from "./config/env";
import { errorHandler } from "./middleware/error-handler";
import { notFoundHandler } from "./middleware/not-found";
import { apiRouter } from "./routes";
import { healthRouter } from "./routes/health.route";

/** Applies the deployment's proxy topology so rate limiting sees real client IPs. */
function configureTrustProxy(app: express.Express): void {
  const value = env.TRUST_PROXY;
  if (!value) {
    return;
  }
  if (value === "true") {
    app.set("trust proxy", 1);
    return;
  }
  const hops = Number(value);
  if (Number.isInteger(hops) && hops >= 0) {
    app.set("trust proxy", hops);
  }
}

export function createApp(): express.Express {
  const app = express();

  app.disable("x-powered-by");
  configureTrustProxy(app);
  app.use(helmet());

  // The Android client does not enforce CORS. Only enable it for explicitly
  // allowed browser origins; in production leave it off unless a web client
  // exists. Development keeps the permissive default for convenience.
  const corsOrigins =
    env.CORS_ORIGINS?.split(",")
      .map((origin) => origin.trim())
      .filter(Boolean) ?? [];
  if (corsOrigins.length > 0) {
    app.use(cors({ origin: corsOrigins }));
  } else if (env.NODE_ENV !== "production") {
    app.use(cors());
  }

  app.use(express.json({ limit: "1mb" }));
  app.use(express.urlencoded({ extended: true }));

  app.use("/health", healthRouter);
  app.use("/api/v1", apiRouter);

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}

export const app = createApp();
