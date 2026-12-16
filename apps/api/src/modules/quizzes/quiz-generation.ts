import type { TechInsight } from "@prisma/client";
import { z } from "zod";

const generatedOptionSchema = z.object({
  optionText: z.string().trim().min(1).max(400),
  isCorrect: z.boolean(),
});

const generatedQuestionSchema = z.object({
  questionText: z.string().trim().min(10).max(600),
  explanation: z.string().trim().min(10).max(1500),
  options: z.array(generatedOptionSchema).length(4),
});

/**
 * Shape the AI must return. Beyond Zod's structural checks, a quiz is only
 * publishable when every question has exactly one answer and no question or
 * option is duplicated.
 */
export const generatedQuizSchema = z
  .object({
    questions: z.array(generatedQuestionSchema).min(3).max(5),
  })
  .superRefine((quiz, ctx) => {
    const seenQuestions = new Set<string>();

    quiz.questions.forEach((question, questionIndex) => {
      const questionKey = question.questionText.toLowerCase();
      if (seenQuestions.has(questionKey)) {
        ctx.addIssue({
          code: "custom",
          path: ["questions", questionIndex, "questionText"],
          message: "Duplicate question text",
        });
      }
      seenQuestions.add(questionKey);

      if (question.options.filter((option) => option.isCorrect).length !== 1) {
        ctx.addIssue({
          code: "custom",
          path: ["questions", questionIndex, "options"],
          message: "Each question must have exactly one correct option",
        });
      }

      const seenOptions = new Set<string>();
      question.options.forEach((option, optionIndex) => {
        const optionKey = option.optionText.toLowerCase();
        if (seenOptions.has(optionKey)) {
          ctx.addIssue({
            code: "custom",
            path: ["questions", questionIndex, "options", optionIndex, "optionText"],
            message: "Duplicate option text",
          });
        }
        seenOptions.add(optionKey);
      });
    });
  });

export type GeneratedQuiz = z.infer<typeof generatedQuizSchema>;
export type GeneratedQuizQuestion = GeneratedQuiz["questions"][number];

export class QuizGenerationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "QuizGenerationError";
  }
}

export type QuizSourceInsight = Pick<
  TechInsight,
  "title" | "introduction" | "body" | "practicalExample" | "realWorldApplication" | "keyTakeaway"
>;

/** Prompt for a short, insight-grounded quiz in a strict JSON shape. */
export function buildQuizPrompt(insight: QuizSourceInsight): {
  system: string;
  user: string;
} {
  const system = [
    "You write short knowledge-check quizzes for a mobile tech-learning app.",
    "Every question must be answerable from the provided insight alone.",
    "Return JSON only, with this exact shape:",
    '{"questions":[{"questionText":"...","explanation":"...","options":[{"optionText":"...","isCorrect":true}]}]}',
    "Rules:",
    "- 3 to 5 questions.",
    "- Exactly 4 options per question with exactly one correct option.",
    "- Distractors must be plausible but clearly wrong to a reader of the insight.",
    "- No duplicate questions or options.",
    "- The explanation must say why the correct answer is right.",
    "- Do not use markdown fences or add any text outside the JSON object.",
  ].join("\n");

  const user = [
    `Title: ${insight.title}`,
    `Introduction: ${insight.introduction}`,
    `Body: ${insight.body}`,
    `Practical example: ${insight.practicalExample}`,
    `Real-world application: ${insight.realWorldApplication}`,
    `Key takeaway: ${insight.keyTakeaway}`,
    "Write the quiz now.",
  ].join("\n\n");

  return { system, user };
}

/** Extracts and validates the JSON object from a raw model response. */
export function parseGeneratedQuiz(raw: string): GeneratedQuiz {
  const start = raw.indexOf("{");
  const end = raw.lastIndexOf("}");
  if (start === -1 || end <= start) {
    throw new QuizGenerationError("AI response did not contain a JSON object");
  }

  let json: unknown;
  try {
    json = JSON.parse(raw.slice(start, end + 1));
  } catch {
    throw new QuizGenerationError("AI response was not valid JSON");
  }

  const parsed = generatedQuizSchema.safeParse(json);
  if (!parsed.success) {
    const reasons = parsed.error.issues.map((issue) => issue.message).join("; ");
    throw new QuizGenerationError(`AI quiz failed validation: ${reasons}`);
  }

  return parsed.data;
}

function shuffle<T>(items: T[], random: () => number): T[] {
  const result = [...items];
  for (let index = result.length - 1; index > 0; index -= 1) {
    const swapIndex = Math.floor(random() * (index + 1));
    const current = result[index];
    const other = result[swapIndex];
    if (current === undefined || other === undefined) {
      continue;
    }
    result[index] = other;
    result[swapIndex] = current;
  }
  return result;
}

/**
 * Randomizes option order so the correct answer is not always in the same
 * position. Shuffling happens once, before the quiz is persisted.
 */
export function shuffleQuizOptions(
  quiz: GeneratedQuiz,
  random: () => number = Math.random,
): GeneratedQuiz {
  return {
    questions: quiz.questions.map((question) => ({
      ...question,
      options: shuffle(question.options, random),
    })),
  };
}
