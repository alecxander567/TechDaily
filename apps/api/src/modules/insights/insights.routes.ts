import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { aiRateLimiter } from "../../middleware/rate-limit";
import { validateQuery } from "../../middleware/validate";
import { insightsController } from "./insights.controller";
import { insightListQuerySchema } from "./insights.schema";

export const insightsRouter = Router();

insightsRouter.use(authenticate);

// Fixed paths before /:insightId so "categories" is not captured as an id.
insightsRouter.get("/categories", insightsController.categories);
insightsRouter.post("/today/generate", aiRateLimiter, insightsController.generateToday);
insightsRouter.get("/", validateQuery(insightListQuerySchema), insightsController.list);
insightsRouter.get("/:insightId", insightsController.detail);
