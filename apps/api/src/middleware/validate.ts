import type { NextFunction, Request, Response } from "express";
import type { ZodType } from "zod";
import { AppError } from "../shared/errors/app-error";

function invalidData(error: { issues: { path: PropertyKey[]; message: string }[] }): AppError {
  return new AppError(
    400,
    "VALIDATION_ERROR",
    "The submitted data is invalid",
    error.issues.map((issue) => ({
      path: issue.path.map(String).join("."),
      message: issue.message,
    })),
  );
}

export function validateBody(schema: ZodType) {
  return (req: Request, _res: Response, next: NextFunction): void => {
    const result = schema.safeParse(req.body);
    if (!result.success) {
      next(invalidData(result.error));
      return;
    }

    req.body = result.data;
    next();
  };
}

export function validateQuery(schema: ZodType) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const result = schema.safeParse(req.query);
    if (!result.success) {
      next(invalidData(result.error));
      return;
    }

    // Express 5 exposes req.query as a getter; store parsed values separately.
    res.locals.query = result.data;
    next();
  };
}
