import request from "supertest";
import { describe, expect, it, vi } from "vitest";

const { queryRaw } = vi.hoisted(() => ({ queryRaw: vi.fn() }));

vi.mock("../src/database/prisma", () => ({
  prisma: { $queryRaw: queryRaw },
}));

// Imported after the mock is registered.
import { app } from "../src/app";

describe("GET /health", () => {
  it("reports the API as healthy", async () => {
    const response = await request(app).get("/health");

    expect(response.status).toBe(200);
    expect(response.body).toMatchObject({ status: "ok" });
  });
});

describe("GET /health/ready", () => {
  it("reports ready when the database responds", async () => {
    queryRaw.mockResolvedValueOnce([{ "1": 1 }]);

    const response = await request(app).get("/health/ready");

    expect(response.status).toBe(200);
    expect(response.body).toEqual({ status: "ready" });
  });

  it("reports unavailable when the database is unreachable", async () => {
    queryRaw.mockRejectedValueOnce(new Error("connection refused"));

    const response = await request(app).get("/health/ready");

    expect(response.status).toBe(503);
    expect(response.body).toEqual({ status: "unavailable" });
  });
});

describe("unknown routes", () => {
  it("returns the standard error shape", async () => {
    const response = await request(app).get("/does-not-exist");

    expect(response.status).toBe(404);
    expect(response.body).toMatchObject({ error: { code: "NOT_FOUND" } });
  });
});
