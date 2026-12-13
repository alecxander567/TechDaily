import { AppError } from "../../shared/errors/app-error";
import {
  toChallengeDetail,
  toChallengeSummary,
  toPublicAttempt,
} from "../../shared/types/challenge";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { programmingLanguagesRepository } from "../programming-languages/programming-languages.repository";
import type { SaveAttemptInput } from "./challenges.schema";
import { challengesRepository } from "./challenges.repository";

async function requirePublishedChallenge(challengeId: string) {
  const challenge = await challengesRepository.findPublishedById(challengeId);
  if (!challenge) {
    throw new AppError(404, "NOT_FOUND", "Challenge not found");
  }
  return challenge;
}

async function requireActiveLanguage(languageId: string) {
  const language = await programmingLanguagesRepository.findActiveById(languageId);
  if (!language) {
    throw new AppError(
      400,
      "INVALID_LANGUAGE",
      "The selected programming language is not available",
    );
  }
  return language;
}

export const challengesService = {
  async list(pagination: Pagination) {
    const { items, total } = await challengesRepository.listPublished(pagination);
    return paginated(items.map(toChallengeSummary), total, pagination);
  },

  async getDetail(challengeId: string) {
    const challenge = await requirePublishedChallenge(challengeId);
    return toChallengeDetail(challenge);
  },

  async getHints(challengeId: string) {
    await requirePublishedChallenge(challengeId);
    const hints = await challengesRepository.listHints(challengeId);
    return hints.map((hint) => ({
      id: hint.id,
      content: hint.content,
      sortOrder: hint.sortOrder,
    }));
  },

  async getReferenceSolution(challengeId: string, languageId?: string) {
    const challenge = await requirePublishedChallenge(challengeId);

    if (!languageId) {
      return { languageId: null, solution: challenge.referenceSolution };
    }

    const version = await challengesRepository.findLanguageVersion(challengeId, languageId);
    if (!version) {
      throw new AppError(
        404,
        "NOT_FOUND",
        "No reference solution is available for the selected language",
      );
    }

    return { languageId, solution: version.referenceSolution };
  },

  async listAttemptsForChallenge(userId: string, challengeId: string) {
    await requirePublishedChallenge(challengeId);
    const attempts = await challengesRepository.listAttemptsForChallenge(userId, challengeId);
    return attempts.map(toPublicAttempt);
  },

  async saveAttempt(userId: string, challengeId: string, input: SaveAttemptInput) {
    await requirePublishedChallenge(challengeId);
    await requireActiveLanguage(input.languageId);

    const attempt = await challengesRepository.saveAttempt(
      userId,
      challengeId,
      input.languageId,
      input.solutionText,
    );
    return toPublicAttempt(attempt);
  },

  async completeAttempt(userId: string, challengeId: string, languageId: string) {
    await requirePublishedChallenge(challengeId);
    await requireActiveLanguage(languageId);

    const existing = await challengesRepository.findAttempt(userId, challengeId, languageId);
    if (!existing) {
      throw new AppError(404, "NOT_FOUND", "Save a solution before marking the challenge complete");
    }

    if (existing.status === "COMPLETED") {
      return toPublicAttempt(existing);
    }

    const attempt = await challengesRepository.completeAttempt(userId, challengeId, languageId);
    return toPublicAttempt(attempt);
  },

  async listMyAttempts(userId: string, pagination: Pagination) {
    const { items, total } = await challengesRepository.listAttempts(userId, pagination);
    return paginated(items.map(toPublicAttempt), total, pagination);
  },
};
