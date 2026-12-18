import request from "supertest";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { app } from "../src/app";
import { env } from "../src/config/env";
import { prisma } from "../src/database/prisma";
import { calendarDateToUtc, dateInTimeZone } from "../src/shared/utils/date";
import { hasTestDatabase, resetDatabase } from "./test-db";

// Challenge generation calls an AI provider; the daily-content test controls it.
vi.mock("../src/modules/challenges/challenge-generation.service", () => ({
  challengeGenerationService: { ensureForDate: vi.fn().mockResolvedValue(null) },
}));
// Solution review uses the same provider factory; individual tests inject a fake.
vi.mock("../src/integrations/ai/ai-provider.factory", () => ({
  getAiProvider: vi.fn(),
}));

import { challengeGenerationService } from "../src/modules/challenges/challenge-generation.service";
import { getAiProvider } from "../src/integrations/ai/ai-provider.factory";

async function registerUser(email: string): Promise<string> {
  const response = await request(app)
    .post("/api/v1/auth/register")
    .send({ email, password: "password123", displayName: email.split("@")[0] });
  return response.body.tokens.accessToken as string;
}

function auth(token: string) {
  return { Authorization: `Bearer ${token}` };
}

describe.skipIf(!hasTestDatabase)("coding challenges", () => {
  let languageId: string;

  beforeEach(async () => {
    await resetDatabase();
    const language = await prisma.programmingLanguage.create({
      data: { name: "Java", slug: "java" },
    });
    languageId = language.id;
  });

  async function createChallenge(options: { status?: "DRAFT" | "PUBLISHED" } = {}) {
    return prisma.codingChallenge.create({
      data: {
        title: "Two Sum",
        description: "Find two numbers that add up to the target.",
        difficulty: "MEDIUM",
        category: "Arrays",
        requirements: "- Return two indexes",
        examples: "twoSum([2, 7], 9) -> [0, 1]",
        referenceSolution: "Use a hash map of seen values.",
        status: options.status ?? "PUBLISHED",
        publishedAt: options.status === "DRAFT" ? null : new Date(),
        hints: {
          create: [
            { content: "Try a hash map", sortOrder: 1 },
            { content: "Store each value's index", sortOrder: 2 },
          ],
        },
        languageVersions: {
          create: [
            {
              languageId,
              starterCode: "class Solution {}",
              referenceSolution: "class Solution { /* Java */ }",
            },
          ],
        },
      },
    });
  }

  it("requires authentication", async () => {
    const response = await request(app).get("/api/v1/challenges");
    expect(response.status).toBe(401);
  });

  it("lists only published challenges with pagination", async () => {
    const token = await registerUser("list@test.techdaily");
    await createChallenge();
    await createChallenge({ status: "DRAFT" });

    const response = await request(app).get("/api/v1/challenges?page=1&limit=10").set(auth(token));

    expect(response.status).toBe(200);
    expect(response.body.items).toHaveLength(1);
    expect(response.body.items[0]).toMatchObject({
      title: "Two Sum",
      difficulty: "MEDIUM",
      hintsCount: 2,
    });
    expect(response.body.pagination).toMatchObject({ page: 1, limit: 10, total: 1 });
    expect(response.body.items[0].referenceSolution).toBeUndefined();
    expect(response.body.items[0].hints).toBeUndefined();
  });

  it("returns challenge detail without hints or the reference solution", async () => {
    const token = await registerUser("detail@test.techdaily");
    const challenge = await createChallenge();

    const response = await request(app).get(`/api/v1/challenges/${challenge.id}`).set(auth(token));

    expect(response.status).toBe(200);
    expect(response.body.challenge).toMatchObject({
      id: challenge.id,
      requirements: "- Return two indexes",
      hintsCount: 2,
    });
    expect(response.body.challenge.referenceSolution).toBeUndefined();
    expect(response.body.challenge.hints).toBeUndefined();
    expect(response.body.challenge.languageVersions[0]).toMatchObject({
      starterCode: "class Solution {}",
      language: { slug: "java" },
    });
  });

  it("returns 404 for unpublished challenges", async () => {
    const token = await registerUser("draft@test.techdaily");
    const draft = await createChallenge({ status: "DRAFT" });

    const response = await request(app).get(`/api/v1/challenges/${draft.id}`).set(auth(token));
    expect(response.status).toBe(404);
  });

  it("reveals hints in order and the reference solution on demand", async () => {
    const token = await registerUser("hints@test.techdaily");
    const challenge = await createChallenge();

    const hints = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/hints`)
      .set(auth(token));
    expect(hints.status).toBe(200);
    expect(hints.body.hints.map((hint: { content: string }) => hint.content)).toEqual([
      "Try a hash map",
      "Store each value's index",
    ]);

    const generic = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/solution`)
      .set(auth(token));
    expect(generic.status).toBe(200);
    expect(generic.body.solution).toBe("Use a hash map of seen values.");

    const specific = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/solution?languageId=${languageId}`)
      .set(auth(token));
    expect(specific.status).toBe(200);
    expect(specific.body).toMatchObject({ languageId, solution: "class Solution { /* Java */ }" });

    const missing = await request(app)
      .get(
        `/api/v1/challenges/${challenge.id}/solution?languageId=00000000-0000-0000-0000-000000000000`,
      )
      .set(auth(token));
    expect(missing.status).toBe(404);
  });

  it("saves and updates one attempt per user, challenge, and language", async () => {
    const token = await registerUser("attempt@test.techdaily");
    const challenge = await createChallenge();

    const first = await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "first draft" });
    expect(first.status).toBe(200);
    expect(first.body.attempt).toMatchObject({
      solutionText: "first draft",
      status: "IN_PROGRESS",
    });

    const second = await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "improved draft" });
    expect(second.status).toBe(200);
    expect(second.body.attempt.id).toBe(first.body.attempt.id);
    expect(second.body.attempt.solutionText).toBe("improved draft");

    const attempts = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token));
    expect(attempts.body.attempts).toHaveLength(1);
  });

  it("keeps attempts isolated between users", async () => {
    const first = await registerUser("first@test.techdaily");
    const second = await registerUser("second@test.techdaily");
    const challenge = await createChallenge();

    await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(first))
      .send({ languageId, solutionText: "private solution" });

    const secondAttempts = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(second));
    expect(secondAttempts.body.attempts).toHaveLength(0);

    const history = await request(app).get("/api/v1/challenges/attempts").set(auth(second));
    expect(history.body.items).toHaveLength(0);
  });

  it("completes an attempt only after it was saved", async () => {
    const token = await registerUser("complete@test.techdaily");
    const challenge = await createChallenge();

    const missing = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/complete`)
      .set(auth(token))
      .send({ languageId });
    expect(missing.status).toBe(404);

    await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "done" });

    const completed = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/complete`)
      .set(auth(token))
      .send({ languageId });
    expect(completed.status).toBe(200);
    expect(completed.body.attempt.status).toBe("COMPLETED");
    expect(completed.body.attempt.completedAt).toBeTruthy();

    const history = await request(app).get("/api/v1/challenges/attempts").set(auth(token));
    expect(history.body.items[0]).toMatchObject({
      status: "COMPLETED",
      challenge: { title: "Two Sum" },
    });
  });

  it("reviews a saved solution with the AI provider and stores the verdict", async () => {
    const token = await registerUser("review@test.techdaily");
    const stranger = await registerUser("review-stranger@test.techdaily");
    const challenge = await createChallenge();

    const missing = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/review`)
      .set(auth(token))
      .send({ languageId });
    expect(missing.status).toBe(404);

    await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "for (int i = 0; i < n; i++) return i;" });

    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue(
        JSON.stringify({
          verdict: "CORRECT",
          feedback:
            "Nice work: the loop returns the expected index. Keep the early return for clarity.",
        }),
      ),
    });

    const reviewed = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/review`)
      .set(auth(token))
      .send({ languageId });
    expect(reviewed.status).toBe(200);
    expect(reviewed.body.attempt).toMatchObject({
      verdict: "CORRECT",
      reviewFeedback: expect.stringContaining("Nice work"),
    });

    const history = await request(app)
      .get(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token));
    expect(history.body.attempts[0]).toMatchObject({ verdict: "CORRECT" });

    // Another user has no attempt to review, so the owner's solution stays private.
    const foreign = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/review`)
      .set(auth(stranger))
      .send({ languageId });
    expect(foreign.status).toBe(404);
  });

  it("maps review failures to 503 and leaves the attempt unreviewed", async () => {
    const token = await registerUser("review-fail@test.techdaily");
    const challenge = await createChallenge();
    vi.spyOn(console, "warn").mockImplementation(() => undefined);

    await request(app)
      .put(`/api/v1/challenges/${challenge.id}/attempt`)
      .set(auth(token))
      .send({ languageId, solutionText: "return 0;" });

    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue("not json"),
    });

    const failed = await request(app)
      .post(`/api/v1/challenges/${challenge.id}/review`)
      .set(auth(token))
      .send({ languageId });
    expect(failed.status).toBe(503);

    const attempt = await prisma.userChallengeAttempt.findFirstOrThrow({
      where: { challengeId: challenge.id },
    });
    expect(attempt.verdict).toBeNull();
  });

  it("returns today's published daily content in the content timezone", async () => {
    const token = await registerUser("daily@test.techdaily");
    const challenge = await createChallenge();

    const empty = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(empty.status).toBe(200);
    expect(empty.body.dailyContent.challenge).toBeNull();

    const detailed = await prisma.codingChallenge.findUniqueOrThrow({
      where: { id: challenge.id },
      include: { hints: true, languageVersions: { include: { language: true } } },
    });
    vi.mocked(challengeGenerationService.ensureForDate).mockResolvedValueOnce(detailed);

    const generated = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(generated.status).toBe(200);
    expect(generated.body.dailyContent.challenge).toMatchObject({
      id: challenge.id,
      title: "Two Sum",
    });

    const contentDate = calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE));
    await prisma.dailyContent.create({
      data: {
        contentDate,
        timezonePolicy: env.CONTENT_TIMEZONE,
        challengeId: challenge.id,
        status: "PUBLISHED",
        publishedAt: new Date(),
      },
    });

    const response = await request(app).get("/api/v1/daily-content/today").set(auth(token));
    expect(response.status).toBe(200);
    expect(response.body.dailyContent).toMatchObject({
      date: dateInTimeZone(env.CONTENT_TIMEZONE),
      challenge: { id: challenge.id, title: "Two Sum" },
    });
  });
});
