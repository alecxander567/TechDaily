import { describe, expect, it } from "vitest";
import {
  mergeStories,
  type HackerNewsStory,
} from "../src/integrations/hacker-news/hacker-news.client";
import { extractImageUrl } from "../src/integrations/hacker-news/article-image";

function story(overrides: Partial<HackerNewsStory> = {}): HackerNewsStory {
  return {
    hnId: 1,
    title: "A story",
    url: "https://example.com",
    author: "alice",
    score: 100,
    commentsCount: 10,
    storyTime: new Date("2026-12-15T01:00:00Z"),
    ...overrides,
  };
}

describe("mergeStories", () => {
  it("deduplicates stories and keeps the richest fields", () => {
    const merged = mergeStories(
      [story({ hnId: 7, url: null, author: "unknown", score: 50 })],
      [story({ hnId: 7, url: "https://example.com/7", author: "bob", score: 120 })],
    );

    expect(merged).toHaveLength(1);
    expect(merged[0]).toMatchObject({
      hnId: 7,
      url: "https://example.com/7",
      author: "bob",
      score: 120,
    });
  });

  it("ranks by score and then by comment count", () => {
    const merged = mergeStories([
      story({ hnId: 1, score: 10, commentsCount: 5 }),
      story({ hnId: 2, score: 90, commentsCount: 1 }),
      story({ hnId: 3, score: 90, commentsCount: 40 }),
    ]);

    expect(merged.map((item) => item.hnId)).toEqual([3, 2, 1]);
  });

  it("returns an empty list when there are no sources", () => {
    expect(mergeStories()).toEqual([]);
  });
});

describe("extractImageUrl", () => {
  it("reads an Open Graph image in either attribute order", () => {
    const first = '<meta property="og:image" content="https://cdn.example.com/a.png">';
    const second = '<meta content="/cover.jpg" property="og:image">';

    expect(extractImageUrl(first, "https://example.com/post")).toBe(
      "https://cdn.example.com/a.png",
    );
    expect(extractImageUrl(second, "https://example.com/post")).toBe(
      "https://example.com/cover.jpg",
    );
  });

  it("falls back to the Twitter image", () => {
    const html = '<meta name="twitter:image" content="https://cdn.example.com/t.png">';
    expect(extractImageUrl(html, "https://example.com/post")).toBe("https://cdn.example.com/t.png");
  });

  it("decodes HTML entities in image URLs", () => {
    const html = '<meta property="og:image" content="https://cdn.example.com/a.png?w=1&amp;h=2">';
    expect(extractImageUrl(html, "https://example.com/post")).toBe(
      "https://cdn.example.com/a.png?w=1&h=2",
    );
  });

  it("returns null when no image metadata exists", () => {
    expect(extractImageUrl("<html><head></head></html>", "https://example.com")).toBeNull();
  });
});
