import { env } from "../../config/env";

/** The GitHub repository fields used to build a daily insight. */
export interface GithubRepository {
  name: string;
  fullName: string;
  description: string | null;
  htmlUrl: string;
  cloneUrl: string;
  language: string | null;
  topics: string[];
  stars: number;
  forks: number;
}

interface GithubSearchItem {
  name?: string;
  full_name?: string;
  description?: string | null;
  html_url?: string;
  clone_url?: string;
  language?: string | null;
  topics?: string[];
  stargazers_count?: number;
  forks_count?: number;
}

const REQUEST_TIMEOUT_MS = 10_000;
const SEARCH_WINDOW_DAYS = 14;
const CANDIDATE_LIMIT = 25;
const DAY_MS = 86_400_000;

async function githubFetch(path: string, accept: string): Promise<Response> {
  if (!env.GITHUB_TOKEN) {
    throw new Error("GITHUB_TOKEN is not configured");
  }
  const response = await fetch(new URL(path, env.GITHUB_API_URL), {
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
    headers: {
      Accept: accept,
      Authorization: `Bearer ${env.GITHUB_TOKEN}`,
      "User-Agent": "TechDaily",
      "X-GitHub-Api-Version": "2022-11-28",
    },
  });
  if (!response.ok) {
    throw new Error(`GitHub request failed with status ${response.status}`);
  }
  return response;
}

function isoDateDaysAgo(days: number): string {
  return new Date(Date.now() - days * DAY_MS).toISOString().slice(0, 10);
}

/**
 * Picks one repository from the ranked candidates. Using the content date
 * keeps the choice stable for a whole day and rotating on the next day.
 */
export function pickRepository(
  repositories: GithubRepository[],
  contentDate: Date,
): GithubRepository | null {
  if (repositories.length === 0) {
    return null;
  }
  const dayNumber = Math.floor(contentDate.getTime() / DAY_MS);
  return repositories[dayNumber % repositories.length] ?? null;
}

async function searchPopularRepositories(): Promise<GithubRepository[]> {
  const query = encodeURIComponent(`stars:>1000 pushed:>=${isoDateDaysAgo(SEARCH_WINDOW_DAYS)}`);
  const response = await githubFetch(
    `search/repositories?q=${query}&sort=stars&order=desc&per_page=${CANDIDATE_LIMIT}`,
    "application/vnd.github+json",
  );
  const data = (await response.json()) as { items?: GithubSearchItem[] };

  return (data.items ?? []).flatMap((item) => {
    if (!item.name || !item.full_name || !item.html_url) {
      return [];
    }
    return [
      {
        name: item.name,
        fullName: item.full_name,
        description: item.description ?? null,
        htmlUrl: item.html_url,
        cloneUrl: item.clone_url ?? "",
        language: item.language ?? null,
        topics: item.topics ?? [],
        stars: item.stargazers_count ?? 0,
        forks: item.forks_count ?? 0,
      },
    ];
  });
}

async function fetchReadme(fullName: string): Promise<string> {
  try {
    const response = await githubFetch(`repos/${fullName}/readme`, "application/vnd.github.raw");
    return await response.text();
  } catch {
    // A repository without a readable README is still a valid spotlight.
    return "";
  }
}

export const githubClient = {
  async fetchDailyRepository(
    contentDate: Date,
  ): Promise<{ repository: GithubRepository; readme: string } | null> {
    const repositories = await searchPopularRepositories();
    const repository = pickRepository(repositories, contentDate);
    if (!repository) {
      return null;
    }
    return { repository, readme: await fetchReadme(repository.fullName) };
  },
};
