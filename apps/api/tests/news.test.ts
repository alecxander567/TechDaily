import request from "supertest";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { app } from "../src/app";
import { env } from "../src/config/env";
import { prisma } from "../src/database/prisma";
import {
  hackerNewsClient,
  type HackerNewsStory,
} from "../src/integrations/hacker-news/hacker-news.client";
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

function story(overrides: Partial<HackerNewsStory> = {}): HackerNewsStory {
  return {
    hnId: 1,
    title: "A story",
    url: "https://example.com",
    author: "alice",
    score: 120,
    commentsCount: 8,
    storyTime: new Date("2026-12-15T01:00:00Z"),
    ...overrides,
  };
}

describe.skipIf(!hasTestDatabase)("tech news", () => {
  beforeEach(async () => {
    await resetDatabase();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("requires authentication", async () => {
    const response = await request(app).get("/api/v1/news/today");
    expect(response.status).toBe(401);
  });

  it("fetches once and serves the cached daily snapshot", async () => {
    const token = await registerUser("news@test.techdaily");
    const spy = vi
      .spyOn(hackerNewsClient, "fetchDailyStories")
      .mockResolvedValue([story(), story({ hnId: 2, title: "Second story", score: 80 })]);

    const first = await request(app).get("/api/v1/news/today").set(auth(token));
    expect(first.status).toBe(200);
    expect(first.body.news.items).toHaveLength(2);
    expect(first.body.news.items[0]).toMatchObject({
      hnId: 1,
      rank: 1,
      title: "A story",
      discussionUrl: "https://news.ycombinator.com/item?id=1",
    });

    const second = await request(app).get("/api/v1/news/today").set(auth(token));
    expect(second.status).toBe(200);
    expect(second.body.news.items).toHaveLength(2);
    expect(spy).toHaveBeenCalledTimes(1);
    expect(await prisma.techNewsItem.count()).toBe(2);
  });

  it("returns the cached snapshot when the upstream APIs fail", async () => {
    const token = await registerUser("cached@test.techdaily");
    await prisma.techNewsItem.create({
      data: {
        contentDate: calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE)),
        hnId: 9,
        rank: 1,
        title: "Cached story",
        author: "bob",
        score: 10,
        commentsCount: 1,
        storyTime: new Date(),
      },
    });
    vi.spyOn(hackerNewsClient, "fetchDailyStories").mockRejectedValue(new Error("down"));

    const response = await request(app).get("/api/v1/news/today").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.news.items[0].title).toBe("Cached story");
  });

  it("returns 502 when the upstream APIs fail without a cache", async () => {
    const token = await registerUser("offline@test.techdaily");
    vi.spyOn(hackerNewsClient, "fetchDailyStories").mockRejectedValue(new Error("down"));

    const response = await request(app).get("/api/v1/news/today").set(auth(token));
    expect(response.status).toBe(502);
    expect(response.body.error.code).toBe("NEWS_UNAVAILABLE");
  });
});
