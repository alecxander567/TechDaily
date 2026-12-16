import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { prisma } from "../src/database/prisma";
import { hasTestDatabase, resetDatabase } from "./test-db";

async function registerUser(email: string): Promise<string> {
  const response = await request(app)
    .post("/api/v1/auth/register")
    .send({ email, password: "password123", displayName: email.split("@")[0] });
  return response.body.tokens.accessToken as string;
}

function auth(token: string) {
  return { Authorization: `Bearer ${token}` };
}

interface DeliveredQuestion {
  id: string;
  questionText: string;
  options: { id: string; optionText: string }[];
}

describe.skipIf(!hasTestDatabase)("quizzes", () => {
  let insightId: string;

  beforeEach(async () => {
    await resetDatabase();

    const category = await prisma.techCategory.create({
      data: { name: "APIs", slug: "apis" },
    });
    const insight = await prisma.techInsight.create({
      data: {
        title: "Idempotency keys",
        categoryId: category.id,
        introduction: "Intro",
        body: "Body",
        practicalExample: "Example",
        realWorldApplication: "Application",
        keyTakeaway: "Takeaway",
        estimatedReadMinutes: 3,
        status: "PUBLISHED",
        publishedAt: new Date(),
      },
    });
    insightId = insight.id;

    for (let index = 1; index <= 3; index += 1) {
      await prisma.quizQuestion.create({
        data: {
          insightId,
          questionText: `Question ${index}?`,
          explanation: `Explanation ${index}`,
          sortOrder: index,
          options: {
            create: [1, 2, 3, 4].map((optionNumber) => ({
              optionText: `Q${index} option ${optionNumber}`,
              isCorrect: optionNumber === 1,
              sortOrder: optionNumber,
            })),
          },
        },
      });
    }
  });

  it("requires authentication", async () => {
    const response = await request(app).get(`/api/v1/insights/${insightId}/quiz`);
    expect(response.status).toBe(401);
  });

  it("delivers questions without answer keys or explanations", async () => {
    const token = await registerUser("quiz-delivery@test.techdaily");
    const response = await request(app).get(`/api/v1/insights/${insightId}/quiz`).set(auth(token));

    expect(response.status).toBe(200);
    expect(response.body.quiz.questions).toHaveLength(3);
    expect(response.body.quiz.questions[0].options).toHaveLength(4);
    expect(response.body.quiz.questions[0].options[0]).toMatchObject({
      id: expect.any(String),
      optionText: expect.any(String),
    });
    expect(response.body.quiz.questions[0].options[0].isCorrect).toBeUndefined();
    expect(response.body.quiz.questions[0].explanation).toBeUndefined();
  });

  it("starts one attempt at a time and scores submissions server-side", async () => {
    const token = await registerUser("quiz-submit@test.techdaily");

    const started = await request(app)
      .post(`/api/v1/insights/${insightId}/quiz-attempts`)
      .set(auth(token));
    expect(started.status).toBe(201);
    const attemptId = started.body.attempt.id as string;
    expect(started.body.attempt.questions[0].options[0].isCorrect).toBeUndefined();

    const resumed = await request(app)
      .post(`/api/v1/insights/${insightId}/quiz-attempts`)
      .set(auth(token));
    expect(resumed.body.attempt.id).toBe(attemptId);

    const questions = started.body.attempt.questions as DeliveredQuestion[];
    const responses = questions.map((question, index) => ({
      questionId: question.id,
      // The first question is answered correctly, the rest incorrectly.
      selectedOptionId: question.options[index === 0 ? 0 : 1]!.id,
    }));

    const submitted = await request(app)
      .post(`/api/v1/quiz-attempts/${attemptId}/submit`)
      .set(auth(token))
      .send({ responses });

    expect(submitted.status).toBe(200);
    expect(submitted.body.result).toMatchObject({
      id: attemptId,
      score: 1,
      totalQuestions: 3,
    });
    expect(submitted.body.result.questions[0]).toMatchObject({
      isCorrect: true,
      explanation: "Explanation 1",
      correctOptionId: questions[0]!.options[0]!.id,
    });
    expect(submitted.body.result.questions[0].options[0]).toMatchObject({ isCorrect: true });

    const history = await request(app)
      .get(`/api/v1/insights/${insightId}/quiz-attempts`)
      .set(auth(token));
    expect(history.status).toBe(200);
    expect(history.body.items).toHaveLength(1);
    expect(history.body.items[0]).toMatchObject({ id: attemptId, score: 1 });

    const result = await request(app).get(`/api/v1/quiz-attempts/${attemptId}`).set(auth(token));
    expect(result.status).toBe(200);
    expect(result.body.result.score).toBe(1);
  });

  it("rejects a second submission, partial answers, and foreign attempts", async () => {
    const owner = await registerUser("quiz-owner@test.techdaily");
    const stranger = await registerUser("quiz-stranger@test.techdaily");

    const started = await request(app)
      .post(`/api/v1/insights/${insightId}/quiz-attempts`)
      .set(auth(owner));
    const attemptId = started.body.attempt.id as string;
    const questions = started.body.attempt.questions as DeliveredQuestion[];
    const responses = questions.map((question) => ({
      questionId: question.id,
      selectedOptionId: question.options[0]!.id,
    }));

    const foreign = await request(app)
      .get(`/api/v1/quiz-attempts/${attemptId}`)
      .set(auth(stranger));
    expect(foreign.status).toBe(404);

    const partial = await request(app)
      .post(`/api/v1/quiz-attempts/${attemptId}/submit`)
      .set(auth(owner))
      .send({ responses: responses.slice(0, 1) });
    expect(partial.status).toBe(400);

    const first = await request(app)
      .post(`/api/v1/quiz-attempts/${attemptId}/submit`)
      .set(auth(owner))
      .send({ responses });
    expect(first.status).toBe(200);
    expect(first.body.result.score).toBe(3);

    const second = await request(app)
      .post(`/api/v1/quiz-attempts/${attemptId}/submit`)
      .set(auth(owner))
      .send({ responses });
    expect(second.status).toBe(409);

    const unsubmitted = await request(app)
      .get(`/api/v1/quiz-attempts/${attemptId}`)
      .set(auth(stranger));
    expect(unsubmitted.status).toBe(404);
  });

  it("hides the quiz of an unpublished insight", async () => {
    const token = await registerUser("quiz-draft@test.techdaily");
    await prisma.techInsight.update({ where: { id: insightId }, data: { status: "DRAFT" } });

    const response = await request(app).get(`/api/v1/insights/${insightId}/quiz`).set(auth(token));
    expect(response.status).toBe(404);
  });
});
