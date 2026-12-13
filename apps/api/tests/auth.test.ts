import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { hasTestDatabase, resetDatabase } from "./test-db";

const credentials = {
  email: "learner@test.techdaily",
  password: "password123",
  displayName: "Learner",
};

describe.skipIf(!hasTestDatabase)("authentication", () => {
  beforeEach(resetDatabase);

  it("registers a user and returns tokens without exposing the password hash", async () => {
    const response = await request(app).post("/api/v1/auth/register").send(credentials);

    expect(response.status).toBe(201);
    expect(response.body.user).toMatchObject({
      email: credentials.email,
      displayName: credentials.displayName,
      role: "USER",
    });
    expect(response.body.user.passwordHash).toBeUndefined();
    expect(response.body.tokens).toMatchObject({ tokenType: "Bearer" });
    expect(response.body.tokens.accessToken).toBeTruthy();
    expect(response.body.tokens.refreshToken).toBeTruthy();
  });

  it("rejects duplicate registration and invalid input", async () => {
    await request(app).post("/api/v1/auth/register").send(credentials);
    const duplicate = await request(app).post("/api/v1/auth/register").send(credentials);
    expect(duplicate.status).toBe(409);
    expect(duplicate.body.error.code).toBe("EMAIL_IN_USE");

    const invalid = await request(app)
      .post("/api/v1/auth/register")
      .send({ email: "not-an-email", password: "short", displayName: "" });
    expect(invalid.status).toBe(400);
    expect(invalid.body.error.code).toBe("VALIDATION_ERROR");
  });

  it("logs in with valid credentials and rejects wrong ones", async () => {
    await request(app).post("/api/v1/auth/register").send(credentials);

    const login = await request(app)
      .post("/api/v1/auth/login")
      .send({ email: credentials.email, password: credentials.password });
    expect(login.status).toBe(200);
    expect(login.body.tokens.accessToken).toBeTruthy();

    const wrongPassword = await request(app)
      .post("/api/v1/auth/login")
      .send({ email: credentials.email, password: "wrong-password" });
    expect(wrongPassword.status).toBe(401);

    const unknownUser = await request(app)
      .post("/api/v1/auth/login")
      .send({ email: "nobody@test.techdaily", password: credentials.password });
    expect(unknownUser.status).toBe(401);
  });

  it("protects the current-user endpoint", async () => {
    const registration = await request(app).post("/api/v1/auth/register").send(credentials);
    const accessToken = registration.body.tokens.accessToken as string;

    const unauthorized = await request(app).get("/api/v1/auth/me");
    expect(unauthorized.status).toBe(401);

    const invalid = await request(app)
      .get("/api/v1/auth/me")
      .set("Authorization", "Bearer not-a-token");
    expect(invalid.status).toBe(401);

    const authorized = await request(app)
      .get("/api/v1/auth/me")
      .set("Authorization", `Bearer ${accessToken}`);
    expect(authorized.status).toBe(200);
    expect(authorized.body.user.email).toBe(credentials.email);
  });

  it("rotates refresh tokens and rejects a reused token", async () => {
    const registration = await request(app).post("/api/v1/auth/register").send(credentials);
    const originalRefresh = registration.body.tokens.refreshToken as string;

    const refreshed = await request(app)
      .post("/api/v1/auth/refresh")
      .send({ refreshToken: originalRefresh });
    expect(refreshed.status).toBe(200);
    expect(refreshed.body.tokens.refreshToken).not.toBe(originalRefresh);

    const reused = await request(app)
      .post("/api/v1/auth/refresh")
      .send({ refreshToken: originalRefresh });
    expect(reused.status).toBe(401);
  });

  it("revokes the refresh token on logout", async () => {
    const registration = await request(app).post("/api/v1/auth/register").send(credentials);
    const refreshToken = registration.body.tokens.refreshToken as string;

    const logout = await request(app).post("/api/v1/auth/logout").send({ refreshToken });
    expect(logout.status).toBe(204);

    const refreshed = await request(app).post("/api/v1/auth/refresh").send({ refreshToken });
    expect(refreshed.status).toBe(401);
  });
});
