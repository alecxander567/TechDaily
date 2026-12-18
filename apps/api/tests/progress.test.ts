import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { prisma } from "../src/database/prisma";
import { addDays, calendarDateToUtc, dateInTimeZone, startOfWeek } from "../src/shared/utils/date";
import { hasTestDatabase, resetDatabase } from "./test-db";

async function registerUser(email: string) {
  const response = await request(app)
    .post("/api/v1/auth/register")
    .send({ email, password: "password123", displayName: email.split("@")[0] });
  return {
    token: response.body.tokens.accessToken as string,
    userId: response.body.user.id as string,
  };
}

function auth(token: string) {
  return { Authorization: `Bearer ${token}` };
}

interface DeliveredQuestion {
  id: string;
  options: { id: string }[];
}

describe.skipIf(!hasTestDatabase)("learning progress", () => {
  let languageId: string;
  let challengeId: string;
  let insightId: string;

  beforeEach(async () => {
    await resetDatabase();

    const language = await prisma.programmingLanguage.create({
      data: { name: "Java", slug: "java" },
    });
    languageId = language.id;

    const challenge = await prisma.codingChallenge.create({
      data: {
        title: "Two Sum",
        description: "Find two numbers that add up to the target.",
        difficulty: "MEDIUM",
        category: "Arrays",
        requirements: "Return two indexes",
        examples: "twoSum([2, 7], 9) -> [0, 1]",
        referenceSolution: "Hash map",
        status: "PUBLISHED",
        publishedAt: new Date(),
        languageVersions: {
          create: [{ languageId, starterCode: "", referenceSolution: "Hash map" }],
        },
      },
    });
    challengeId = challenge.id;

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

    for (let index = 1; index <= 2; index += 1) {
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

  async function completeChallenge(token: string) {
    await request(app)
      .put(`/api/v1/challenges/${challengeId}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "done" });
    return request(app)
      .post(`/api/v1/challenges/${challengeId}/complete`)
      .set(auth(token))
      .send({ languageId });
  }

  /** Starts and submits a quiz with `correct` answers. */
  async function submitQuiz(token: string, correct: number) {
    const started = await request(app)
      .post(`/api/v1/insights/${insightId}/quiz-attempts`)
      .set(auth(token));
    const questions = started.body.attempt.questions as DeliveredQuestion[];
    const responses = questions.map((question, index) => ({
      questionId: question.id,
      selectedOptionId: question.options[index < correct ? 0 : 1]!.id,
    }));
    return request(app)
      .post(`/api/v1/quiz-attempts/${started.body.attempt.id}/submit`)
      .set(auth(token))
      .send({ responses });
  }

  async function seedActivity(
    userId: string,
    date: string,
    activityType: "CHALLENGE_COMPLETED" | "QUIZ_COMPLETED" = "CHALLENGE_COMPLETED",
  ) {
    await prisma.dailyActivity.create({
      data: {
        userId,
        activityDate: calendarDateToUtc(date),
        activityType,
        referenceId: `seed-${activityType}-${date}`,
      },
    });
  }

  it("requires authentication", async () => {
    const response = await request(app).get("/api/v1/progress/overview");
    expect(response.status).toBe(401);
  });

  it("records a challenge completion exactly once", async () => {
    const { token, userId } = await registerUser("progress-challenge@test.techdaily");

    expect((await completeChallenge(token)).status).toBe(200);
    // Completing again is idempotent and must not add a second activity.
    expect((await completeChallenge(token)).status).toBe(200);

    expect(await prisma.dailyActivity.count({ where: { userId } })).toBe(1);

    const history = await request(app).get("/api/v1/progress/history").set(auth(token));
    expect(history.status).toBe(200);
    expect(history.body.items).toHaveLength(1);
    expect(history.body.items[0]).toMatchObject({
      activityType: "CHALLENGE_COMPLETED",
      title: "Two Sum",
      detail: "MEDIUM · Arrays",
    });
    expect(history.body.pagination).toMatchObject({ page: 1, total: 1 });

    const overview = await request(app).get("/api/v1/progress/overview").set(auth(token));
    expect(overview.status).toBe(200);
    expect(overview.body.overview).toMatchObject({
      timezone: "UTC",
      streak: { current: 1, longest: 1, activeToday: true },
      totals: { activeDays: 1, challengesCompleted: 1, quizzesCompleted: 0 },
    });
  });

  it("records a submitted quiz with its score", async () => {
    const { token, userId } = await registerUser("progress-quiz@test.techdaily");

    const submitted = await submitQuiz(token, 1);
    expect(submitted.status).toBe(200);

    expect(await prisma.dailyActivity.count({ where: { userId } })).toBe(1);

    const history = await request(app).get("/api/v1/progress/history").set(auth(token));
    expect(history.body.items[0]).toMatchObject({
      activityType: "QUIZ_COMPLETED",
      title: "Idempotency keys",
      detail: "1 of 2 correct",
    });

    const overview = await request(app).get("/api/v1/progress/overview").set(auth(token));
    expect(overview.body.overview.totals).toMatchObject({
      quizzesCompleted: 1,
      quizAveragePercent: 50,
    });
  });

  it("keeps progress private to each user", async () => {
    const owner = await registerUser("progress-owner@test.techdaily");
    const stranger = await registerUser("progress-stranger@test.techdaily");

    await completeChallenge(owner.token);

    const strangerHistory = await request(app)
      .get("/api/v1/progress/history")
      .set(auth(stranger.token));
    expect(strangerHistory.body.items).toHaveLength(0);

    const strangerOverview = await request(app)
      .get("/api/v1/progress/overview")
      .set(auth(stranger.token));
    expect(strangerOverview.body.overview.totals).toMatchObject({
      activeDays: 0,
      challengesCompleted: 0,
    });
    expect(strangerOverview.body.overview.streak.current).toBe(0);

    const ownerHistory = await request(app).get("/api/v1/progress/history").set(auth(owner.token));
    expect(ownerHistory.body.items).toHaveLength(1);
  });

  it("computes streaks and summaries from persisted dates", async () => {
    const { token, userId } = await registerUser("progress-streak@test.techdaily");
    const today = dateInTimeZone("UTC");

    // A current 3-day run ending today and an older 4-day run.
    for (const offset of [0, -1, -2]) {
      await seedActivity(userId, addDays(today, offset));
    }
    for (const offset of [-10, -9, -8, -7]) {
      await seedActivity(userId, addDays(today, offset), "QUIZ_COMPLETED");
    }

    const first = await request(app).get("/api/v1/progress/overview").set(auth(token));
    expect(first.status).toBe(200);
    expect(first.body.overview.streak).toMatchObject({
      current: 3,
      longest: 4,
      activeToday: true,
      lastActivityDate: today,
    });
    expect(first.body.overview.totals).toMatchObject({
      activeDays: 7,
      challengesCompleted: 3,
      quizzesCompleted: 4,
    });

    // Week and month summaries count only the seeded dates in their range.
    const weekStart = startOfWeek(today);
    const weekEnd = addDays(weekStart, 6);
    const seededDates = [0, -1, -2, -10, -9, -8, -7].map((offset) => addDays(today, offset));
    const weekDates = seededDates.filter((date) => date >= weekStart && date <= weekEnd);
    const challengeDates = [0, -1, -2].map((offset) => addDays(today, offset));
    expect(first.body.overview.thisWeek.activeDays).toBe(new Set(weekDates).size);
    expect(first.body.overview.thisWeek.challengesCompleted).toBe(
      weekDates.filter((date) => challengeDates.includes(date)).length,
    );

    const monthStart = `${today.slice(0, 7)}-01`;
    const monthDates = seededDates.filter((date) => date >= monthStart && date <= today);
    expect(first.body.overview.thisMonth.activeDays).toBe(monthDates.length);

    // Repeated requests are stable: streak and totals are derived, not mutated.
    const second = await request(app).get("/api/v1/progress/overview").set(auth(token));
    expect(second.body.overview).toEqual(first.body.overview);

    const streak = await request(app).get("/api/v1/progress/streak").set(auth(token));
    expect(streak.body.streak).toMatchObject({ current: 3, longest: 4, today });
  });

  it("dates activities in the user's timezone", async () => {
    const { token, userId } = await registerUser("progress-timezone@test.techdaily");
    const timezone = "Pacific/Kiritimati";

    const updated = await request(app)
      .put("/api/v1/users/me/preferences")
      .set(auth(token))
      .send({ timezone });
    expect(updated.status).toBe(200);

    const before = dateInTimeZone(timezone);
    await completeChallenge(token);
    const after = dateInTimeZone(timezone);

    const activity = await prisma.dailyActivity.findFirstOrThrow({ where: { userId } });
    const recorded = activity.activityDate.toISOString().slice(0, 10);
    expect([before, after]).toContain(recorded);
  });
});
