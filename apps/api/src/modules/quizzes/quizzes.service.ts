import { AppError } from "../../shared/errors/app-error";
import { toDeliveryQuestion } from "../../shared/types/quiz";
import { paginated, type Pagination } from "../../shared/utils/pagination";
import { activityDateForUser } from "../progress/activity";
import { quizGenerationService } from "./quiz-generation.service";
import type { SubmitQuizAttemptInput } from "./quizzes.schema";
import { quizzesRepository, type QuizAttemptWithResponses } from "./quizzes.repository";

async function requirePublishedInsight(insightId: string) {
  const insight = await quizzesRepository.findPublishedInsight(insightId);
  if (!insight) {
    throw new AppError(404, "NOT_FOUND", "Insight not found");
  }
  return insight;
}

function toAttemptSummary(attempt: {
  id: string;
  score: number;
  totalQuestions: number;
  startedAt: Date;
  submittedAt: Date | null;
}) {
  return {
    id: attempt.id,
    score: attempt.score,
    totalQuestions: attempt.totalQuestions,
    startedAt: attempt.startedAt,
    submittedAt: attempt.submittedAt,
  };
}

/** Full result with answer keys and explanations, only after submission. */
function toResult(attempt: QuizAttemptWithResponses) {
  return {
    id: attempt.id,
    insightId: attempt.insightId,
    score: attempt.score,
    totalQuestions: attempt.totalQuestions,
    startedAt: attempt.startedAt,
    submittedAt: attempt.submittedAt,
    questions: [...attempt.responses]
      .sort((left, right) => left.question.sortOrder - right.question.sortOrder)
      .map((response) => ({
        questionId: response.question.id,
        questionText: response.question.questionText,
        explanation: response.question.explanation,
        selectedOptionId: response.selectedOptionId,
        correctOptionId: response.question.options.find((option) => option.isCorrect)?.id ?? null,
        isCorrect: response.isCorrect,
        options: response.question.options.map((option) => ({
          id: option.id,
          optionText: option.optionText,
          isCorrect: option.isCorrect,
        })),
      })),
  };
}

export const quizzesService = {
  async getQuiz(insightId: string) {
    await requirePublishedInsight(insightId);
    const questions = await quizGenerationService.ensureForInsight(insightId);
    return {
      insightId,
      questions: questions.map(toDeliveryQuestion),
    };
  },

  /**
   * Starts an attempt, or resumes the user's open one. Attempts are unlimited
   * after submission, but only one unfinished attempt exists at a time.
   */
  async startAttempt(insightId: string, userId: string) {
    await requirePublishedInsight(insightId);
    const questions = await quizGenerationService.ensureForInsight(insightId);

    const openAttempt = await quizzesRepository.findOpenAttempt(userId, insightId);
    const attempt =
      openAttempt ?? (await quizzesRepository.createAttempt(userId, insightId, questions.length));

    return {
      id: attempt.id,
      insightId,
      score: attempt.score,
      totalQuestions: attempt.totalQuestions,
      startedAt: attempt.startedAt,
      submittedAt: attempt.submittedAt,
      questions: questions.map(toDeliveryQuestion),
    };
  },

  async submitAttempt(attemptId: string, userId: string, input: SubmitQuizAttemptInput) {
    const attempt = await quizzesRepository.findAttemptForUser(attemptId, userId);
    if (!attempt) {
      throw new AppError(404, "NOT_FOUND", "Quiz attempt not found");
    }
    if (attempt.submittedAt) {
      throw new AppError(409, "CONFLICT", "This quiz attempt was already submitted");
    }

    const questions = await quizzesRepository.findQuestionsWithAnswers(attempt.insightId);
    if (questions.length === 0) {
      throw new AppError(409, "CONFLICT", "This quiz has no questions");
    }
    if (input.responses.length !== questions.length) {
      throw new AppError(400, "VALIDATION_ERROR", "Answer every question before submitting");
    }

    const questionById = new Map(questions.map((question) => [question.id, question]));
    const answered = new Set<string>();
    const evaluated = input.responses.map((response) => {
      const question = questionById.get(response.questionId);
      if (!question) {
        throw new AppError(400, "VALIDATION_ERROR", "A response references an unknown question");
      }
      if (answered.has(response.questionId)) {
        throw new AppError(400, "VALIDATION_ERROR", "Each question can be answered once");
      }
      answered.add(response.questionId);

      const option = question.options.find(
        (candidate) => candidate.id === response.selectedOptionId,
      );
      if (!option) {
        throw new AppError(
          400,
          "VALIDATION_ERROR",
          "A selected option does not belong to its question",
        );
      }

      return {
        questionId: question.id,
        selectedOptionId: option.id,
        isCorrect: option.isCorrect,
      };
    });

    const score = evaluated.filter((response) => response.isCorrect).length;
    const activityDate = await activityDateForUser(userId);
    const submitted = await quizzesRepository.submitAttempt(attemptId, score, evaluated, {
      userId,
      activityDate,
    });
    return toResult(submitted);
  },

  async getAttempt(attemptId: string, userId: string) {
    const attempt = await quizzesRepository.findAttemptForUser(attemptId, userId);
    if (!attempt) {
      throw new AppError(404, "NOT_FOUND", "Quiz attempt not found");
    }
    if (!attempt.submittedAt) {
      throw new AppError(409, "CONFLICT", "This quiz attempt has not been submitted");
    }
    return toResult(attempt);
  },

  async listAttempts(insightId: string, userId: string, pagination: Pagination) {
    await requirePublishedInsight(insightId);
    const { items, total } = await quizzesRepository.listAttemptsForInsight(
      userId,
      insightId,
      pagination,
    );
    return paginated(items.map(toAttemptSummary), total, pagination);
  },
};
