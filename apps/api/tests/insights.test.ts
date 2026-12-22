import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { env } from "../src/config/env";
import { prisma } from "../src/database/prisma";
import { calendarDateToUtc, dateInTimeZone } from "../src/shared/utils/date";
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

describe.skipIf(!hasTestDatabase)("tech insights", () => {
  let categoryId: string;

  beforeEach(async () => {
    await resetDatabase();
    const category = await prisma.techCategory.create({
      data: { name: "Databases", slug: "databases", description: "Data storage" },
    });
    categoryId = category.id;
  });

  async function createInsight(
    options: { status?: "DRAFT" | "PUBLISHED"; categoryId?: string; title?: string } = {},
  ) {
    return prisma.techInsight.create({
      data: {
        title: options.title ?? "Indexes",
        categoryId: options.categoryId ?? categoryId,
        introduction: "Short introduction",
        body: "Main body",
        practicalExample: "CREATE INDEX ...",
        realWorldApplication: "Faster lookups",
        keyTakeaway: "Index what you query",
        estimatedReadMinutes: 4,
        status: options.status ?? "PUBLISHED",
        publishedAt: options.status === "DRAFT" ? null : new Date(),
      },
    });
  }

  it("requires authentication", async () => {
    const response = await request(app).get("/api/v1/insights");
    expect(response.status).toBe(401);
  });

  it("lists only published insights and filters by category", async () => {
    const token = await registerUser("insights@test.techdaily");
    const otherCategory = await prisma.techCategory.create({
      data: { name: "AI", slug: "ai" },
    });
    await createInsight();
    await createInsight({ status: "DRAFT", title: "Draft insight" });
    await createInsight({ categoryId: otherCategory.id, title: "Other category" });

    const all = await request(app).get("/api/v1/insights?page=1&limit=10").set(auth(token));
    expect(all.status).toBe(200);
    expect(all.body.items).toHaveLength(2);
    expect(all.body.pagination).toMatchObject({ page: 1, limit: 10, total: 2 });
    expect(all.body.items[0].body).toBeUndefined();

    const filtered = await request(app).get("/api/v1/insights?category=databases").set(auth(token));
    expect(filtered.status).toBe(200);
    expect(filtered.body.items).toHaveLength(1);
    expect(filtered.body.items[0]).toMatchObject({
      title: "Indexes",
      category: { slug: "databases" },
    });
  });

  it("returns insight detail and hides drafts", async () => {
    const token = await registerUser("detail@test.techdaily");
    const published = await createInsight();
    const draft = await createInsight({ status: "DRAFT", title: "Hidden" });

    const response = await request(app).get(`/api/v1/insights/${published.id}`).set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.insight).toMatchObject({
      id: published.id,
      title: "Indexes",
      body: "Main body",
      practicalExample: "CREATE INDEX ...",
      realWorldApplication: "Faster lookups",
      keyTakeaway: "Index what you query",
      isBookmarked: false,
      bookmarkId: null,
      quizCompleted: false,
    });

    const user = await prisma.user.findUniqueOrThrow({
      where: { email: "detail@test.techdaily" },
    });
    await prisma.quizAttempt.create({
      data: {
        userId: user.id,
        insightId: published.id,
        totalQuestions: 3,
        score: 2,
        submittedAt: new Date(),
      },
    });
    const afterQuiz = await request(app).get(`/api/v1/insights/${published.id}`).set(auth(token));
    expect(afterQuiz.body.insight.quizCompleted).toBe(true);

    const list = await request(app).get("/api/v1/insights").set(auth(token));
    expect(list.body.items.find((item: { id: string }) => item.id === published.id)).toMatchObject({
      quizCompleted: true,
    });

    const hidden = await request(app).get(`/api/v1/insights/${draft.id}`).set(auth(token));
    expect(hidden.status).toBe(404);
  });

  it("lists categories with published insight counts", async () => {
    const token = await registerUser("categories@test.techdaily");
    await createInsight();
    await createInsight({ status: "DRAFT", title: "Not counted" });

    const response = await request(app).get("/api/v1/insights/categories").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.categories).toEqual([
      expect.objectContaining({ slug: "databases", insightsCount: 1 }),
    ]);
  });

  it("returns today's insight from daily content", async () => {
    const token = await registerUser("daily-insight@test.techdaily");
    const insight = await createInsight();
    await prisma.dailyContent.create({
      data: {
        contentDate: calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE)),
        timezonePolicy: env.CONTENT_TIMEZONE,
        insightId: insight.id,
        status: "PUBLISHED",
        publishedAt: new Date(),
      },
    });

    const response = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.dailyContent).toMatchObject({
      date: dateInTimeZone(env.CONTENT_TIMEZONE),
      challenge: null,
      insight: { id: insight.id, title: "Indexes", quizCompleted: false },
    });
  });
});
