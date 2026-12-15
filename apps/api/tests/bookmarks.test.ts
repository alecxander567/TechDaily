import request from "supertest";
import { beforeEach, describe, expect, it } from "vitest";
import { app } from "../src/app";
import { prisma } from "../src/database/prisma";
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

describe.skipIf(!hasTestDatabase)("bookmarks", () => {
  let categoryId: string;
  let insightId: string;

  beforeEach(async () => {
    await resetDatabase();
    const category = await prisma.techCategory.create({
      data: { name: "Databases", slug: "databases" },
    });
    categoryId = category.id;
    const insight = await prisma.techInsight.create({
      data: {
        title: "Indexes",
        categoryId,
        introduction: "Intro",
        body: "Body",
        practicalExample: "Example",
        realWorldApplication: "Application",
        keyTakeaway: "Takeaway",
        estimatedReadMinutes: 4,
        status: "PUBLISHED",
        publishedAt: new Date(),
      },
    });
    insightId = insight.id;
  });

  it("requires authentication", async () => {
    const response = await request(app).get("/api/v1/bookmarks");
    expect(response.status).toBe(401);
  });

  it("adds a bookmark once, lists it, marks the insight, and removes it", async () => {
    const token = await registerUser("bookmark@test.techdaily");

    const created = await request(app)
      .post("/api/v1/bookmarks")
      .set(auth(token))
      .send({ targetType: "INSIGHT", targetId: insightId });
    expect(created.status).toBe(201);
    expect(created.body.bookmark).toMatchObject({
      targetType: "INSIGHT",
      targetId: insightId,
      insight: { id: insightId, title: "Indexes" },
    });

    const duplicate = await request(app)
      .post("/api/v1/bookmarks")
      .set(auth(token))
      .send({ targetType: "INSIGHT", targetId: insightId });
    expect(duplicate.status).toBe(200);
    expect(duplicate.body.bookmark.id).toBe(created.body.bookmark.id);

    const list = await request(app).get("/api/v1/bookmarks").set(auth(token));
    expect(list.status).toBe(200);
    expect(list.body.items).toHaveLength(1);
    expect(list.body.pagination.total).toBe(1);

    const detail = await request(app).get(`/api/v1/insights/${insightId}`).set(auth(token));
    expect(detail.body.insight.isBookmarked).toBe(true);
    expect(detail.body.insight.bookmarkId).toBe(created.body.bookmark.id);

    const removed = await request(app)
      .delete(`/api/v1/bookmarks/${created.body.bookmark.id}`)
      .set(auth(token));
    expect(removed.status).toBe(204);

    const afterRemoval = await request(app).get("/api/v1/bookmarks").set(auth(token));
    expect(afterRemoval.body.items).toHaveLength(0);
  });

  it("rejects unsupported target types and unpublished insights", async () => {
    const token = await registerUser("invalid@test.techdaily");

    const unsupported = await request(app)
      .post("/api/v1/bookmarks")
      .set(auth(token))
      .send({ targetType: "CHALLENGE", targetId: insightId });
    expect(unsupported.status).toBe(400);

    const draft = await prisma.techInsight.create({
      data: {
        title: "Draft",
        categoryId,
        introduction: "Intro",
        body: "Body",
        practicalExample: "Example",
        realWorldApplication: "Application",
        keyTakeaway: "Takeaway",
        estimatedReadMinutes: 2,
        status: "DRAFT",
      },
    });
    const unpublished = await request(app)
      .post("/api/v1/bookmarks")
      .set(auth(token))
      .send({ targetType: "INSIGHT", targetId: draft.id });
    expect(unpublished.status).toBe(404);
  });

  it("keeps bookmarks isolated between users", async () => {
    const owner = await registerUser("owner@test.techdaily");
    const other = await registerUser("other@test.techdaily");

    const created = await request(app)
      .post("/api/v1/bookmarks")
      .set(auth(owner))
      .send({ targetType: "INSIGHT", targetId: insightId });

    const otherList = await request(app).get("/api/v1/bookmarks").set(auth(other));
    expect(otherList.body.items).toHaveLength(0);

    const otherDelete = await request(app)
      .delete(`/api/v1/bookmarks/${created.body.bookmark.id}`)
      .set(auth(other));
    expect(otherDelete.status).toBe(404);

    const ownerList = await request(app).get("/api/v1/bookmarks").set(auth(owner));
    expect(ownerList.body.items).toHaveLength(1);
  });
});
