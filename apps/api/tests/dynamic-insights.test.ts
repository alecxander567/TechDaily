import request from "supertest";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/integrations/ai/ai-provider.factory", () => ({
  getAiProvider: vi.fn(),
}));

import { app } from "../src/app";
import { env } from "../src/config/env";
import { prisma } from "../src/database/prisma";
import { getAiProvider } from "../src/integrations/ai/ai-provider.factory";
import {
  insightGenerationService,
  insightSourceKeyForDate,
} from "../src/modules/insights/insight-generation.service";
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

function todayContentDate(): Date {
  return calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE));
}

function validInsightJson(): string {
  return JSON.stringify({
    title: "Understanding idempotency keys",
    categorySlug: "software-engineering",
    introduction:
      "An idempotency key lets a client retry a request without repeating its effect. It matters whenever a timeout hides whether a write happened.",
    body: [
      "A client generates a unique key for each logical operation and sends it with every retry.",
      "The server stores the key with the first result and returns that result for later requests with the same key. This turns an ambiguous retry into a safe one.",
      "Keys should be scoped to a user or account and expire eventually so storage stays bounded.",
    ].join("\n\n"),
    practicalExample:
      "POST /payments with Idempotency-Key: 7f6c. The first call charges once; a retried call returns the stored receipt.",
    realWorldApplication:
      "Payment APIs, message queues, and mobile apps that retry uploads after a flaky connection.",
    keyTakeaway: "Retries are only safe when the server can recognize a repeated operation.",
  });
}

describe.skipIf(!hasTestDatabase)("AI-generated daily insights", () => {
  beforeEach(async () => {
    await resetDatabase();
    vi.clearAllMocks();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("generates one AI insight per day and serves it as today's insight", async () => {
    const token = await registerUser("dynamic@test.techdaily");
    const complete = vi.fn().mockResolvedValue(validInsightJson());
    vi.mocked(getAiProvider).mockReturnValue({ name: "fake", complete });

    const insight = await insightGenerationService.ensureForDate(todayContentDate());
    const repeated = await insightGenerationService.ensureForDate(todayContentDate());
    expect(repeated.id).toBe(insight.id);
    expect(complete).toHaveBeenCalledTimes(1);

    await prisma.dailyContent.create({
      data: {
        contentDate: todayContentDate(),
        timezonePolicy: env.CONTENT_TIMEZONE,
        insightId: insight.id,
        status: "PUBLISHED",
        publishedAt: new Date(),
      },
    });

    const response = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(response.status).toBe(200);
    const served = response.body.dailyContent.insight;
    expect(served.title).toBe("Understanding idempotency keys");
    expect(served.category.slug).toBe("software-engineering");
    expect(served.sourceUrl).toBeNull();

    const stored = await prisma.techInsight.findUnique({
      where: { sourceKey: insightSourceKeyForDate(todayContentDate()) },
    });
    expect(stored).not.toBeNull();

    const list = await request(app).get("/api/v1/insights").set(auth(token));
    expect(list.body.items.some((item: { id: string }) => item.id === served.id)).toBe(true);

    const runs = await prisma.contentGenerationRun.findMany({
      where: { contentType: "INSIGHT" },
    });
    expect(runs).toHaveLength(1);
    expect(runs[0]).toMatchObject({ status: "SUCCEEDED", promptVersion: 1 });
  });

  it("keeps today's insight empty when AI generation fails", async () => {
    const token = await registerUser("ai-down@test.techdaily");
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockRejectedValue(new Error("provider down")),
    });

    await expect(insightGenerationService.ensureForDate(todayContentDate())).rejects.toThrow();

    const response = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.dailyContent.insight).toBeNull();

    const runs = await prisma.contentGenerationRun.findMany({
      where: { contentType: "INSIGHT" },
    });
    expect(runs).toHaveLength(1);
    expect(runs[0]?.status).toBe("FAILED");
  });
});
