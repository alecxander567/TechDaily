import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/integrations/ai/ai-provider.factory", () => ({
  getAiProvider: vi.fn(),
}));
vi.mock("../src/modules/quizzes/quizzes.repository", () => ({
  quizzesRepository: {
    findQuestionsByInsight: vi.fn(),
    findPublishedInsight: vi.fn(),
    createQuiz: vi.fn(),
  },
}));
// The audit trail is covered by its own tests; here it just runs the generation.
vi.mock("../src/modules/content-generation/generation-audit", () => ({
  runAuditedGeneration: vi.fn(async (_input: unknown, generate: () => Promise<unknown>) =>
    generate(),
  ),
}));

import { getAiProvider } from "../src/integrations/ai/ai-provider.factory";
import { quizGenerationService } from "../src/modules/quizzes/quiz-generation.service";
import { quizzesRepository } from "../src/modules/quizzes/quizzes.repository";

const insight = {
  title: "Idempotency",
  introduction: "Intro",
  body: "Body",
  practicalExample: "Example",
  realWorldApplication: "Application",
  keyTakeaway: "Takeaway",
};

function validQuizJson(): string {
  const questions = [1, 2, 3].map((index) => ({
    questionText: `Question number ${index} about idempotency?`,
    explanation: `Explanation for question ${index}.`,
    options: ["A", "B", "C", "D"].map((letter, optionIndex) => ({
      optionText: `Option ${letter} for question ${index}`,
      isCorrect: optionIndex === 0,
    })),
  }));
  return JSON.stringify({ questions });
}

describe("quizGenerationService", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
  });

  it("returns stored questions without calling the AI provider", async () => {
    vi.mocked(quizzesRepository.findQuestionsByInsight).mockResolvedValue([
      { id: "question-1" },
    ] as never);

    const questions = await quizGenerationService.ensureForInsight("insight-1");

    expect(questions).toHaveLength(1);
    expect(getAiProvider).not.toHaveBeenCalled();
  });

  it("generates, validates, and stores a quiz on first request", async () => {
    vi.mocked(quizzesRepository.findQuestionsByInsight).mockResolvedValue([]);
    vi.mocked(quizzesRepository.findPublishedInsight).mockResolvedValue(insight as never);
    const complete = vi.fn().mockResolvedValue(validQuizJson());
    vi.mocked(getAiProvider).mockReturnValue({ name: "fake", complete });
    vi.mocked(quizzesRepository.createQuiz).mockResolvedValue([{ id: "question-1" }] as never);

    const questions = await quizGenerationService.ensureForInsight("insight-1");

    expect(complete).toHaveBeenCalledTimes(1);
    expect(quizzesRepository.createQuiz).toHaveBeenCalledWith(
      "insight-1",
      expect.objectContaining({ questions: expect.any(Array) }),
    );
    expect(questions).toHaveLength(1);
  });

  it("maps provider and validation failures to a retryable 503", async () => {
    vi.mocked(quizzesRepository.findQuestionsByInsight).mockResolvedValue([]);
    vi.mocked(quizzesRepository.findPublishedInsight).mockResolvedValue(insight as never);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue("this is not json"),
    });

    await expect(quizGenerationService.ensureForInsight("insight-1")).rejects.toMatchObject({
      statusCode: 503,
      code: "QUIZ_GENERATION_FAILED",
    });
  });
});
