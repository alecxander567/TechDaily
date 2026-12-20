import { env } from "../../config/env";
import { fetchArticleImage } from "./article-image";

/** A normalized Hacker News story from either upstream API. */
export interface HackerNewsStory {
  hnId: number;
  title: string;
  url: string | null;
  imageUrl?: string | null;
  author: string;
  score: number;
  commentsCount: number;
  storyTime: Date;
}

interface FirebaseItem {
  id?: number;
  type?: string;
  title?: string;
  url?: string;
  by?: string;
  score?: number;
  descendants?: number;
  time?: number;
  dead?: boolean;
  deleted?: boolean;
}

interface AlgoliaHit {
  objectID?: string;
  title?: string;
  url?: string;
  author?: string;
  points?: number;
  num_comments?: number;
  created_at_i?: number;
}

const REQUEST_TIMEOUT_MS = 10_000;
// Extra candidates because non-tech stories are filtered out before ranking.
const CANDIDATE_MULTIPLIER = 3;
const UNKNOWN_AUTHOR = "unknown";

// Hacker News is tech-focused, but its front page also carries general news.
// These heuristics keep the daily feed on technology without requiring a story
// to match an allowlist (which would drop legitimate niche tech posts).
const NON_TECH_DOMAINS = [
  "espn.com",
  "si.com",
  "cbssports.com",
  "bleacherreport.com",
  "tmz.com",
  "people.com",
  "eonline.com",
  "usmagazine.com",
];

const NON_TECH_TITLE_PATTERNS = [
  /\b(nfl|nba|mlb|nhl|wnba|fifa|uefa|olympics?|world cup|super bowl|playoffs?|touchdown|home run|wicket)\b/i,
  /\b(election|electoral vote|senate|senator|congress(man|woman)?|parliament|prime minister|president(ial)?|white house|government shutdown)\b/i,
  /\b(actor|actress|celebrity|box office|movie|film|tv show|series finale|album|singer|rapper|grammy|oscars?|emmys?)\b/i,
  /\b(war in|war crime|airstrike|missile strike|troops|military strike|ceasefire)\b/i,
  /\b(murder|homicide|shooting|robbery|arrested|sentenced)\b/i,
  /\b(kardashian|royal family|dating|wedding|divorce)\b/i,
];

function hostOf(url: string | null): string | null {
  if (!url) {
    return null;
  }
  try {
    return new URL(url).hostname.toLowerCase().replace(/^www\./, "");
  } catch {
    return null;
  }
}

/**
 * True when a story looks technology-related. Used before ranking so the
 * daily feed is not filled with sports, politics, or entertainment links.
 */
export function isTechRelated(story: Pick<HackerNewsStory, "title" | "url">): boolean {
  const host = hostOf(story.url);
  if (host && NON_TECH_DOMAINS.some((domain) => host === domain || host.endsWith(`.${domain}`))) {
    return false;
  }
  return !NON_TECH_TITLE_PATTERNS.some((pattern) => pattern.test(story.title));
}

async function getJson<T>(baseUrl: string, path: string): Promise<T> {
  const response = await fetch(new URL(path, baseUrl), {
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
    headers: { Accept: "application/json" },
  });
  if (!response.ok) {
    throw new Error(`Hacker News request failed with status ${response.status}`);
  }
  return (await response.json()) as T;
}

/** Top story ids and their details from the Firebase Hacker News API. */
async function fetchFirebaseStories(limit: number): Promise<HackerNewsStory[]> {
  const ids = await getJson<number[]>(env.HACKER_NEWS_API, "topstories.json");
  const items = await Promise.all(
    ids
      .slice(0, limit)
      .map((id) =>
        getJson<FirebaseItem | null>(env.HACKER_NEWS_API, `item/${id}.json`).catch(() => null),
      ),
  );

  return items.flatMap((item) => {
    if (
      !item ||
      item.type !== "story" ||
      item.dead ||
      item.deleted ||
      !item.title ||
      item.id === undefined
    ) {
      return [];
    }
    return [
      {
        hnId: item.id,
        title: item.title,
        url: item.url ?? null,
        author: item.by ?? UNKNOWN_AUTHOR,
        score: item.score ?? 0,
        commentsCount: item.descendants ?? 0,
        storyTime: item.time ? new Date(item.time * 1000) : new Date(0),
      },
    ];
  });
}

/** Front-page stories and their metadata from the Algolia Hacker News API. */
async function fetchAlgoliaStories(limit: number): Promise<HackerNewsStory[]> {
  const data = await getJson<{ hits?: AlgoliaHit[] }>(
    env.ALGOLIA_HACKER_NEWS_API,
    `search?tags=front_page&hitsPerPage=${limit}`,
  );

  return (data.hits ?? []).flatMap((hit) => {
    const hnId = Number(hit.objectID);
    if (!Number.isInteger(hnId) || hnId <= 0 || !hit.title) {
      return [];
    }
    return [
      {
        hnId,
        title: hit.title,
        url: hit.url ?? null,
        author: hit.author ?? UNKNOWN_AUTHOR,
        score: hit.points ?? 0,
        commentsCount: hit.num_comments ?? 0,
        storyTime: hit.created_at_i ? new Date(hit.created_at_i * 1000) : new Date(0),
      },
    ];
  });
}

/**
 * Deduplicates stories from several sources and ranks them by community score.
 * When a story appears twice, the richer field values are kept.
 */
export function mergeStories(...sources: HackerNewsStory[][]): HackerNewsStory[] {
  const byId = new Map<number, HackerNewsStory>();

  for (const stories of sources) {
    for (const story of stories) {
      const existing = byId.get(story.hnId);
      if (!existing) {
        byId.set(story.hnId, story);
        continue;
      }
      byId.set(story.hnId, {
        hnId: story.hnId,
        title: story.title || existing.title,
        url: story.url ?? existing.url,
        imageUrl: story.imageUrl ?? existing.imageUrl,
        author: story.author !== UNKNOWN_AUTHOR ? story.author : existing.author,
        score: Math.max(existing.score, story.score),
        commentsCount: Math.max(existing.commentsCount, story.commentsCount),
        storyTime: story.storyTime.getTime() > 0 ? story.storyTime : existing.storyTime,
      });
    }
  }

  return [...byId.values()].sort(
    (first, second) => second.score - first.score || second.commentsCount - first.commentsCount,
  );
}

export const hackerNewsClient = {
  /**
   * Collects the day's stories from both configured APIs. One failing source
   * is tolerated; only a total outage rejects.
   */
  async fetchDailyStories(limit: number): Promise<HackerNewsStory[]> {
    const results = await Promise.allSettled([
      fetchFirebaseStories(limit * CANDIDATE_MULTIPLIER),
      fetchAlgoliaStories(limit * CANDIDATE_MULTIPLIER),
    ]);
    const sources = results.flatMap((result) =>
      result.status === "fulfilled" ? [result.value] : [],
    );

    if (sources.length === 0) {
      throw new Error("Hacker News sources are unavailable");
    }

    const ranked = mergeStories(...sources)
      .filter(isTechRelated)
      .slice(0, limit);
    return Promise.all(
      ranked.map(async (story) => ({
        ...story,
        imageUrl: story.url ? await fetchArticleImage(story.url) : null,
      })),
    );
  },
};
