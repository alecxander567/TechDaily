import { describe, expect, it } from "vitest";
import {
  parseGeneratedQuiz,
  QuizGenerationError,
  shuffleQuizOptions,
  type GeneratedQuiz,
} from "../src/modules/quizzes/quiz-generation";

function buildQuestion(index: number, correctIndex = 0) {
  return {
    questionText: `Question number ${index} about the insight?`,
    explanation: `Explanation for question ${index}.`,
    options: ["A", "B", "C", "D"].map((letter, optionIndex) => ({
      optionText: `Option ${letter} for question ${index}`,
      isCorrect: optionIndex === correctIndex,
    })),
  };
}

function buildQuiz(count = 3): GeneratedQuiz {
  return {
    questions: Array.from({ length: count }, (_, index) => buildQuestion(index + 1)),
  };
}

describe("quiz generation parsing", () => {
  it("accepts JSON wrapped in markdown fences", () => {
    const raw = `\`\`\`json\n${JSON.stringify(buildQuiz())}\n\`\`\``;
    const quiz = parseGeneratedQuiz(raw);
    expect(quiz.questions).toHaveLength(3);
    expect(quiz.questions[0]?.options).toHaveLength(4);
  });

  it("rejects a response with fewer than three questions", () => {
    const raw = JSON.stringify(buildQuiz(2));
    expect(() => parseGeneratedQuiz(raw)).toThrow(QuizGenerationError);
  });

  it("rejects a question without exactly one correct option", () => {
    const quiz = buildQuiz();
    const question = quiz.questions[0];
    if (question) {
      question.options[1] = { ...question.options[1]!, isCorrect: true };
    }
    expect(() => parseGeneratedQuiz(JSON.stringify(quiz))).toThrow(/exactly one correct/);
  });

  it("rejects duplicate option text inside a question", () => {
    const quiz = buildQuiz();
    const question = quiz.questions[0];
    if (question) {
      question.options[1] = {
        ...question.options[1]!,
        optionText: question.options[0]!.optionText,
      };
    }
    expect(() => parseGeneratedQuiz(JSON.stringify(quiz))).toThrow(/Duplicate option/);
  });

  it("rejects malformed JSON", () => {
    expect(() => parseGeneratedQuiz("{not json}")).toThrow(/not valid JSON/);
  });

  it("shuffles options while preserving exactly one correct answer", () => {
    const quiz = buildQuiz();
    const shuffled = shuffleQuizOptions(quiz, () => 0.5);

    shuffled.questions.forEach((question, index) => {
      expect(question.options.filter((option) => option.isCorrect)).toHaveLength(1);
      expect(question.options.map((option) => option.optionText).sort()).toEqual(
        quiz.questions[index]!.options.map((option) => option.optionText).sort(),
      );
    });
  });
});
