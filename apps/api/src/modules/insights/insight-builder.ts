import type { GithubRepository } from "../../integrations/github/github.client";

/** The lesson fields generated from a GitHub repository and its README. */
export interface InsightDraft {
  title: string;
  categorySlug: string;
  introduction: string;
  body: string;
  practicalExample: string;
  realWorldApplication: string;
  keyTakeaway: string;
  estimatedReadMinutes: number;
}

export const CATEGORY_LABELS: Record<string, { name: string; description: string }> = {
  "ai-machine-learning": {
    name: "AI & Machine Learning",
    description: "How modern AI systems work and where they help.",
  },
  databases: {
    name: "Databases",
    description: "Data modeling, SQL, and storage systems.",
  },
  "web-development": {
    name: "Web Development",
    description: "How browsers, HTTP, and web APIs fit together.",
  },
  "computer-science": {
    name: "Computer Science",
    description: "Core concepts behind computing.",
  },
  "software-engineering": {
    name: "Software Engineering",
    description: "Practices for building reliable software.",
  },
};

const AI_KEYWORDS = [
  "ai",
  "artificial-intelligence",
  "machine-learning",
  "deep-learning",
  "llm",
  "large-language-model",
  "neural",
  "data-science",
  "generative-ai",
];
const DATABASE_KEYWORDS = [
  "database",
  "sql",
  "postgres",
  "postgresql",
  "mysql",
  "sqlite",
  "mongodb",
  "redis",
  "orm",
  "nosql",
  "data-engineering",
];
const WEB_KEYWORDS = [
  "web",
  "frontend",
  "backend",
  "api",
  "http",
  "rest",
  "react",
  "vue",
  "angular",
  "nodejs",
  "express",
  "nextjs",
  "django",
  "flask",
  "fastapi",
  "css",
  "html",
];
const CS_KEYWORDS = [
  "algorithms",
  "algorithm",
  "data-structures",
  "compiler",
  "operating-system",
  "computer-science",
  "math",
  "distributed-systems",
  "networking",
];

const MAX_BODY_CHARS = 1400;
const MAX_EXAMPLE_CHARS = 700;
const MAX_TITLE_CHARS = 90;

function hasKeyword(haystack: string, keywords: string[]): boolean {
  return keywords.some((keyword) => haystack.includes(keyword));
}

/** Maps a repository to one of the TechDaily insight categories. */
export function categorySlugFor(repository: GithubRepository): string {
  const haystack = [repository.language ?? "", repository.description ?? "", ...repository.topics]
    .join(" ")
    .toLowerCase();

  if (hasKeyword(haystack, AI_KEYWORDS)) {
    return "ai-machine-learning";
  }
  if (hasKeyword(haystack, DATABASE_KEYWORDS)) {
    return "databases";
  }
  if (hasKeyword(haystack, WEB_KEYWORDS)) {
    return "web-development";
  }
  if (hasKeyword(haystack, CS_KEYWORDS)) {
    return "computer-science";
  }
  return "software-engineering";
}

function truncate(text: string, max: number): string {
  const trimmed = text.trim();
  if (trimmed.length <= max) {
    return trimmed;
  }
  const slice = trimmed.slice(0, max);
  const boundary = Math.max(slice.lastIndexOf(". "), slice.lastIndexOf("\n"));
  const cut = boundary > max * 0.6 ? slice.slice(0, boundary + 1) : slice;
  const clean = cut.trim().replace(/[.!?]$/, "");
  return `${clean}…`;
}

/** Strips badges, images, HTML, tables, and code fences from a README. */
export function cleanReadme(markdown: string): string {
  let text = markdown
    .replace(/<!--[\s\S]*?-->/g, " ")
    .replace(/!\[[^\]]*\]\([^)]*\)/g, " ")
    .replace(/\[\]\([^)]*\)/g, " ")
    .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
    .replace(/<[^>]+>/g, " ");
  text = text.replace(/```[\s\S]*?```/g, " ");
  text = text.replace(/`([^`]+)`/g, "$1");

  return text
    .split("\n")
    .filter((line) => !/^\s*\|/.test(line))
    .filter((line) => !/^\s*[-=]{3,}\s*$/.test(line))
    .map((line) => line.replace(/^\s{0,3}#{1,6}\s*/, ""))
    .map((line) => line.replace(/^\s*>\s?/, ""))
    .join("\n")
    .replace(/[ \t]+/g, " ")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

/** Returns the first substantial fenced code block, if the README has one. */
export function extractCodeBlock(markdown: string): string | null {
  const blocks = [...markdown.matchAll(/```[a-zA-Z0-9+#._-]*\r?\n([\s\S]*?)```/g)]
    .map((match) => match[1]?.trim() ?? "")
    .filter((block) => block.length >= 12);
  return blocks[0] ?? null;
}

/** Builds a lesson from repository metadata and its README without inventing facts. */
export function buildInsightDraft(repository: GithubRepository, readme: string): InsightDraft {
  const description = repository.description?.trim();
  const cleaned = cleanReadme(readme);
  const language = repository.language ?? "multiple languages";

  const introduction = truncate(
    description ?? `A popular open-source project written in ${language}.`,
    220,
  );
  const excerpt = cleaned
    ? truncate(cleaned, MAX_BODY_CHARS)
    : "The README is not available, but the repository is public.";
  const facts = [
    `Written in ${language}.`,
    `Starred ${repository.stars.toLocaleString("en-US")} times on GitHub.`,
  ].join(" ");

  const example = extractCodeBlock(readme);
  const topics = repository.topics.slice(0, 6).join(", ");
  const title = description
    ? truncate(`Inside ${repository.name}: ${description}`, MAX_TITLE_CHARS)
    : `Inside ${repository.name}`;

  return {
    title,
    categorySlug: categorySlugFor(repository),
    introduction,
    body: `${excerpt}\n\n${facts}`,
    practicalExample: example
      ? truncate(example, MAX_EXAMPLE_CHARS)
      : `git clone ${repository.cloneUrl || repository.htmlUrl}`,
    realWorldApplication:
      `Explore the source and documentation at ${repository.htmlUrl}.` +
      (topics ? ` Topics: ${topics}.` : ""),
    keyTakeaway: description
      ? truncate(description, 160)
      : `Read ${repository.fullName} to see ${language} code in practice.`,
    estimatedReadMinutes: Math.min(
      5,
      Math.max(1, Math.ceil((excerpt.length + introduction.length) / 900)),
    ),
  };
}
