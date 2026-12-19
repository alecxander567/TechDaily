import type { Request, Response } from "express";
import { codeExecutionService } from "./code-execution.service";
import type { ExecuteCodeInput } from "./code-execution.schema";

export const codeExecutionController = {
  async execute(req: Request, res: Response): Promise<void> {
    const execution = await codeExecutionService.execute(req.body as ExecuteCodeInput);
    res.status(200).json({ execution });
  },
};
