import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { prisma } from "../src/database/prisma";
import { hasTestDatabase, resetDatabase } from "./test-db";

interface RegisteredUser {
  accessToken: string;
  email: string;
}

async function registerUser(email: string): Promise<RegisteredUser> {
  const response = await request(app)
    .post("/api/v1/auth/register")
    .send({
      email,
      password: "password123",
      displayName: email.split("@")[0],
    });
  return { accessToken: response.body.tokens.accessToken as string, email };
}

describe.skipIf(!hasTestDatabase)("profile and preferences", () => {
  let languageId: string;

  beforeEach(async () => {
    await resetDatabase();
    const language = await prisma.programmingLanguage.create({
      data: { name: "Java", slug: "java" },
    });
    languageId = language.id;
  });

  it("updates the profile display name", async () => {
    const user = await registerUser("profile@test.techdaily");

    const response = await request(app)
      .patch("/api/v1/users/me")
      .set("Authorization", `Bearer ${user.accessToken}`)
      .send({ displayName: "New Name" });

    expect(response.status).toBe(200);
    expect(response.body.user.displayName).toBe("New Name");
  });

  it("updates and returns preferences", async () => {
    const user = await registerUser("prefs@test.techdaily");

    const update = await request(app)
      .put("/api/v1/users/me/preferences")
      .set("Authorization", `Bearer ${user.accessToken}`)
      .send({
        experienceLevel: "INTERMEDIATE",
        preferredLanguageId: languageId,
        challengeDifficulty: "MEDIUM",
        reminderEnabled: true,
        reminderTime: "08:30",
        timezone: "Asia/Manila",
      });

    expect(update.status).toBe(200);
    expect(update.body.preferences).toMatchObject({
      experienceLevel: "INTERMEDIATE",
      challengeDifficulty: "MEDIUM",
      reminderEnabled: true,
      reminderTime: "08:30",
      timezone: "Asia/Manila",
      preferredLanguage: { name: "Java" },
    });

    const fetched = await request(app)
      .get("/api/v1/users/me/preferences")
      .set("Authorization", `Bearer ${user.accessToken}`);
    expect(fetched.status).toBe(200);
    expect(fetched.body.preferences.timezone).toBe("Asia/Manila");
  });

  it("keeps each user's preferences isolated", async () => {
    const first = await registerUser("first@test.techdaily");
    const second = await registerUser("second@test.techdaily");

    await request(app)
      .put("/api/v1/users/me/preferences")
      .set("Authorization", `Bearer ${first.accessToken}`)
      .send({ timezone: "Asia/Manila" });

    const secondPreferences = await request(app)
      .get("/api/v1/users/me/preferences")
      .set("Authorization", `Bearer ${second.accessToken}`);

    expect(secondPreferences.body.preferences.timezone).toBe("UTC");
  });

  it("validates timezone, language, and reminder settings", async () => {
    const user = await registerUser("validation@test.techdaily");
    const auth = { Authorization: `Bearer ${user.accessToken}` };

    const badTimezone = await request(app)
      .put("/api/v1/users/me/preferences")
      .set(auth)
      .send({ timezone: "Mars/Olympus_Mons" });
    expect(badTimezone.status).toBe(400);

    const badLanguage = await request(app)
      .put("/api/v1/users/me/preferences")
      .set(auth)
      .send({ preferredLanguageId: "00000000-0000-0000-0000-000000000000" });
    expect(badLanguage.status).toBe(400);
    expect(badLanguage.body.error.code).toBe("INVALID_LANGUAGE");

    const missingReminderTime = await request(app)
      .put("/api/v1/users/me/preferences")
      .set(auth)
      .send({ reminderEnabled: true });
    expect(missingReminderTime.status).toBe(400);
  });

  it("lists active programming languages only for authenticated users", async () => {
    const user = await registerUser("languages@test.techdaily");
    await prisma.programmingLanguage.create({
      data: { name: "Hidden", slug: "hidden", isActive: false },
    });

    const unauthorized = await request(app).get("/api/v1/programming-languages");
    expect(unauthorized.status).toBe(401);

    const response = await request(app)
      .get("/api/v1/programming-languages")
      .set("Authorization", `Bearer ${user.accessToken}`);
    expect(response.status).toBe(200);
    expect(response.body.languages).toEqual([{ id: languageId, name: "Java", slug: "java" }]);
  });
});
