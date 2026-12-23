import type { Request, Response } from "express";
import { parsePagination } from "../../shared/utils/pagination";
import { currentUserId } from "../../shared/utils/request";
import { challengesService } from "./challenges.service";

function challengeIdOf(req: Request): string {
  return req.params.challengeId as string;
}

export const challengesController = {
  async list(req: Request, res: Response): Promise<void> {
    const result = await challengesService.list(currentUserId(req), parsePagination(req.query));
    res.status(200).json(result);
  },

  async detail(req: Request, res: Response): Promise<void> {
    const challenge = await challengesService.getDetail(challengeIdOf(req));
    res.status(200).json({ challenge });
  },

  async generateToday(_req: Request, res: Response): Promise<void> {
    const challenge = await challengesService.generateToday();
    res.status(200).json({ challenge });
  },

  async hints(req: Request, res: Response): Promise<void> {
    const hints = await challengesService.getHints(challengeIdOf(req));
    res.status(200).json({ hints });
  },

  async solution(req: Request, res: Response): Promise<void> {
    const query = res.locals.query as { languageId?: string };
    const solution = await challengesService.getReferenceSolution(
      challengeIdOf(req),
      query.languageId,
    );
    res.status(200).json(solution);
  },

  async attempts(req: Request, res: Response): Promise<void> {
    const attempts = await challengesService.listAttemptsForChallenge(
      currentUserId(req),
      challengeIdOf(req),
    );
    res.status(200).json({ attempts });
  },

  async saveAttempt(req: Request, res: Response): Promise<void> {
    const attempt = await challengesService.saveAttempt(
      currentUserId(req),
      challengeIdOf(req),
      req.body as { languageId: string; solutionText: string },
    );
    res.status(200).json({ attempt });
  },

  async complete(req: Request, res: Response): Promise<void> {
    const attempt = await challengesService.completeAttempt(
      currentUserId(req),
      challengeIdOf(req),
      (req.body as { languageId: string }).languageId,
    );
    res.status(200).json({ attempt });
  },

  async review(req: Request, res: Response): Promise<void> {
    const attempt = await challengesService.reviewAttempt(
      currentUserId(req),
      challengeIdOf(req),
      (req.body as { languageId: string }).languageId,
    );
    res.status(200).json({ attempt });
  },

  async myAttempts(req: Request, res: Response): Promise<void> {
    const result = await challengesService.listMyAttempts(
      currentUserId(req),
      parsePagination(req.query),
    );
    res.status(200).json(result);
  },
};
