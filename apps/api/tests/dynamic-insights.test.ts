import request from "supertest";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { app } from "../src/app";
import { env } from "../src/config/env";
import { prisma } from "../src/database/prisma";
import { githubClient } from "../src/integrations/github/github.client";
import { sourceKeyForDate } from "../src/modules/insights/insight-generation.service";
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

describe.skipIf(!hasTestDatabase)("dynamic insights", () => {
  beforeEach(async () => {
    await resetDatabase();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("generates one GitHub-sourced insight per day and serves it as today's insight", async () => {
    const token = await registerUser("dynamic@test.techdaily");
    const spy = vi.spyOn(githubClient, "fetchDailyRepository").mockResolvedValue({
      repository: {
        name: "example",
        fullName: "acme/example",
        description: "An example database tool",
        htmlUrl: "https://github.com/acme/example",
        cloneUrl: "https://github.com/acme/example.git",
        language: "TypeScript",
        topics: ["database"],
        stars: 1200,
        forks: 30,
      },
      readme: "# Example\n\nA friendly database helper.\n\n```\nnpm install example\n```",
    });

    const first = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(first.status).toBe(200);
    const insight = first.body.dailyContent.insight;
    expect(insight.title).toContain("example");
    expect(insight.category.slug).toBe("databases");

    const second = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(second.body.dailyContent.insight.id).toBe(insight.id);
    expect(spy).toHaveBeenCalledTimes(1);

    const stored = await prisma.techInsight.findUnique({
      where: { sourceKey: sourceKeyForDate(todayContentDate()) },
    });
    expect(stored).not.toBeNull();

    const list = await request(app).get("/api/v1/insights").set(auth(token));
    expect(list.body.items.some((item: { id: string }) => item.id === insight.id)).toBe(true);
  });

  it("still serves the daily content when GitHub generation fails", async () => {
    const token = await registerUser("github-down@test.techdaily");
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
    vi.spyOn(githubClient, "fetchDailyRepository").mockRejectedValue(new Error("rate limited"));

    const response = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.dailyContent.insight).toBeNull();
  });
});
