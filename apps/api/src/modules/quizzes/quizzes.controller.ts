import type { Request, Response } from "express";
import { parsePagination } from "../../shared/utils/pagination";
import { currentUserId } from "../../shared/utils/request";
import type { SubmitQuizAttemptInput } from "./quizzes.schema";
import { quizzesService } from "./quizzes.service";

export const quizzesController = {
  async getQuiz(req: Request, res: Response): Promise<void> {
    const quiz = await quizzesService.getQuiz(req.params.insightId as string);
    res.status(200).json({ quiz });
  },

  async startAttempt(req: Request, res: Response): Promise<void> {
    const attempt = await quizzesService.startAttempt(
      req.params.insightId as string,
      currentUserId(req),
    );
    res.status(201).json({ attempt });
  },

  async submitAttempt(req: Request, res: Response): Promise<void> {
    const result = await quizzesService.submitAttempt(
      req.params.attemptId as string,
      currentUserId(req),
      req.body as SubmitQuizAttemptInput,
    );
    res.status(200).json({ result });
  },

  async getAttempt(req: Request, res: Response): Promise<void> {
    const result = await quizzesService.getAttempt(
      req.params.attemptId as string,
      currentUserId(req),
    );
    res.status(200).json({ result });
  },

  async listAttempts(req: Request, res: Response): Promise<void> {
    const result = await quizzesService.listAttempts(
      req.params.insightId as string,
      currentUserId(req),
      parsePagination(req.query),
    );
    res.status(200).json(result);
  },
};
