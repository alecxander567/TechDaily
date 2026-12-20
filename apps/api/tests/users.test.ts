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

describe.skipIf(!hasTestDatabase)("profile and languages", () => {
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
