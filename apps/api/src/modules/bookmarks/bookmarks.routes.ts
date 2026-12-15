import { Router } from "express";
import { authenticate } from "../../middleware/authenticate";
import { validateBody } from "../../middleware/validate";
import { bookmarksController } from "./bookmarks.controller";
import { createBookmarkSchema } from "./bookmarks.schema";

export const bookmarksRouter = Router();

bookmarksRouter.use(authenticate);

bookmarksRouter.get("/", bookmarksController.list);
bookmarksRouter.post("/", validateBody(createBookmarkSchema), bookmarksController.add);
bookmarksRouter.delete("/:bookmarkId", bookmarksController.remove);
