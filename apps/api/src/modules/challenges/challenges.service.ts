import { env } from "../../config/env";
import { AppError } from "../../shared/errors/app-error";
import { getAiProvider } from "../../integrations/ai/ai-provider.factory";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { dailyContentPublisher } from "../daily-content/daily-content.publisher";
import { challengeGenerationService } from "./challenge-generation.service";
import {
  toChallengeDetail,
  toChallengeSummary,
  toPublicAttempt,
} from "../../shared/types/challenge";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { programmingLanguagesRepository } from "../programming-languages/programming-languages.repository";
import { activityDateForUser } from "../progress/activity";
import { buildReviewPrompt, ChallengeReviewError, parseGeneratedReview } from "./challenge-review";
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
  async list(userId: string, pagination: Pagination) {
    const { items, total } = await challengesRepository.listPublished(pagination, userId);
    return paginated(
      items.map((item) => ({
        ...toChallengeSummary(item),
        completed: item.attempts.length > 0,
      })),
      total,
      pagination,
    );
  },

  async getDetail(challengeId: string) {
    const challenge = await requirePublishedChallenge(challengeId);
    return toChallengeDetail(challenge);
  },

  /** Generates today's challenge on demand (idempotent per date). */
  async generateToday() {
    const contentDate = calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE));
    const challenge = await challengeGenerationService.ensureForDate(contentDate);
    await dailyContentPublisher.linkIfComplete(contentDate);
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

    const existing = await challengesRepository.findAttempt(userId, challengeId, input.languageId);
    const attempt = await challengesRepository.saveAttempt(
      userId,
      challengeId,
      input.languageId,
      input.solutionText,
      existing !== null && existing.solutionText !== input.solutionText,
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

    const activityDate = activityDateForUser();
    const attempt = await challengesRepository.completeAttempt(
      userId,
      challengeId,
      languageId,
      activityDate,
    );
    return toPublicAttempt(attempt);
  },

  /**
   * Reviews the saved solution with the AI provider. The verdict is advisory:
   * the app never executes code, so a CORRECT verdict means the model judged
   * the solution against the stated requirements, not that it was run.
   */
  async reviewAttempt(userId: string, challengeId: string, languageId: string) {
    const challenge = await requirePublishedChallenge(challengeId);
    const language = await requireActiveLanguage(languageId);

    const attempt = await challengesRepository.findAttemptForReview(
      userId,
      challengeId,
      languageId,
    );
    if (!attempt) {
      throw new AppError(404, "NOT_FOUND", "Save a solution before checking it");
    }

    const version = await challengesRepository.findLanguageVersion(challengeId, languageId);

    try {
      const provider = getAiProvider();
      const prompt = buildReviewPrompt({
        challenge,
        languageName: language.name,
        languageReferenceSolution: version?.referenceSolution,
        solutionText: attempt.solutionText,
      });
      const raw = await provider.complete(
        [
          { role: "system", content: prompt.system },
          { role: "user", content: prompt.user },
        ],
        { temperature: 0.2, maxTokens: 1500 },
      );
      const review = parseGeneratedReview(raw);
      const reviewed = await challengesRepository.updateReview(
        attempt.id,
        review.verdict,
        review.feedback,
      );
      return toPublicAttempt(reviewed);
    } catch (error) {
      console.warn(
        `Solution review failed for attempt ${attempt.id}:`,
        error instanceof ChallengeReviewError || error instanceof Error ? error.message : error,
      );
      throw new AppError(
        503,
        "CHALLENGE_REVIEW_FAILED",
        "The solution could not be checked right now. Please try again.",
      );
    }
  },

  async listMyAttempts(userId: string, pagination: Pagination) {
    const { items, total } = await challengesRepository.listAttempts(userId, pagination);
    return paginated(items.map(toPublicAttempt), total, pagination);
  },
};
