import { describe, expect, it } from "vitest";
import { pickRepository, type GithubRepository } from "../src/integrations/github/github.client";
import {
  buildInsightDraft,
  categorySlugFor,
  cleanReadme,
  extractCodeBlock,
} from "../src/modules/insights/insight-builder";

function repository(overrides: Partial<GithubRepository> = {}): GithubRepository {
  return {
    name: "nanoid",
    fullName: "ai/nanoid",
    description: "A tiny secure ID generator",
    htmlUrl: "https://github.com/ai/nanoid",
    cloneUrl: "https://github.com/ai/nanoid.git",
    language: "JavaScript",
    topics: ["javascript", "uuid"],
    stars: 24_000,
    forks: 900,
    ...overrides,
  };
}

describe("categorySlugFor", () => {
  it("maps AI repositories", () => {
    const repo = repository({ language: "Python", topics: ["machine-learning"] });
    expect(categorySlugFor(repo)).toBe("ai-machine-learning");
  });

  it("maps database repositories", () => {
    expect(categorySlugFor(repository({ topics: ["database"] }))).toBe("databases");
  });

  it("maps web repositories", () => {
    expect(categorySlugFor(repository({ topics: ["frontend"] }))).toBe("web-development");
  });

  it("maps computer science repositories", () => {
    expect(categorySlugFor(repository({ topics: ["algorithms"] }))).toBe("computer-science");
  });

  it("defaults to software engineering", () => {
    expect(categorySlugFor(repository({ topics: [] }))).toBe("software-engineering");
  });
});

describe("cleanReadme", () => {
  it("removes badges, images, HTML, and fenced code", () => {
    const readme = [
      "# Title",
      "[![Build](https://img.shields.io/x.svg)](https://ci.example.com)",
      "![logo](logo.png)",
      "<p align=center>Hi</p>",
      "```js",
      "console.log(1)",
      "```",
      "Real paragraph.",
    ].join("\n");

    const cleaned = cleanReadme(readme);
    expect(cleaned).not.toContain("img.shields.io");
    expect(cleaned).not.toContain("logo.png");
    expect(cleaned).not.toContain("<p");
    expect(cleaned).not.toContain("console.log");
    expect(cleaned).toContain("Title");
    expect(cleaned).toContain("Real paragraph.");
  });
});

describe("extractCodeBlock", () => {
  it("returns the first substantial fenced block", () => {
    expect(extractCodeBlock("```\nnpm install nanoid\n```")).toBe("npm install nanoid");
  });

  it("ignores tiny blocks", () => {
    expect(extractCodeBlock("```\nx\n```")).toBeNull();
  });
});

describe("buildInsightDraft", () => {
  it("builds a complete lesson from repository metadata and README", () => {
    const draft = buildInsightDraft(
      repository(),
      "# nanoid\n\nA tiny, secure, URL-friendly unique string ID generator.\n\n```\nnpm install nanoid\n```",
    );

    expect(draft.title).toContain("nanoid");
    expect(draft.body).toContain("tiny, secure");
    expect(draft.practicalExample).toBe("npm install nanoid");
    expect(draft.realWorldApplication).toContain("https://github.com/ai/nanoid");
    expect(draft.keyTakeaway).toBe("A tiny secure ID generator");
    expect(draft.estimatedReadMinutes).toBeGreaterThanOrEqual(1);
  });

  it("falls back to a clone command without a README code block", () => {
    const draft = buildInsightDraft(repository({ description: null }), "");
    expect(draft.practicalExample).toBe("git clone https://github.com/ai/nanoid.git");
    expect(draft.introduction).toContain("JavaScript");
  });
});

describe("pickRepository", () => {
  it("is stable per date and rotates across days", () => {
    const repos = [repository({ name: "one" }), repository({ name: "two" })];
    const day = new Date("2026-12-15T00:00:00Z");
    const next = new Date("2026-12-16T00:00:00Z");

    expect(pickRepository(repos, day)).toBe(pickRepository(repos, day));
    expect(pickRepository(repos, day)).not.toBe(pickRepository(repos, next));
  });

  it("returns null without candidates", () => {
    expect(pickRepository([], new Date())).toBeNull();
  });
});
