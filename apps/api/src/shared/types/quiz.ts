import type { Prisma } from "@prisma/client";

export const quizOptionSelect = {
  id: true,
  optionText: true,
  sortOrder: true,
} satisfies Prisma.QuizOptionSelect;

export const quizQuestionInclude = {
  options: { orderBy: { sortOrder: "asc" }, select: quizOptionSelect },
} satisfies Prisma.QuizQuestionInclude;

export type QuizQuestionPayload = Prisma.QuizQuestionGetPayload<{
  include: typeof quizQuestionInclude;
}>;

/** Question payload safe to send before submission: no answer keys. */
export function toDeliveryQuestion(question: QuizQuestionPayload) {
  return {
    id: question.id,
    questionText: question.questionText,
    sortOrder: question.sortOrder,
    options: question.options.map((option) => ({
      id: option.id,
      optionText: option.optionText,
      sortOrder: option.sortOrder,
    })),
  };
}
