import type { TechNewsItem } from "@prisma/client";

export function toPublicNewsItem(item: TechNewsItem) {
  return {
    id: item.id,
    hnId: item.hnId,
    rank: item.rank,
    title: item.title,
    url: item.url,
    imageUrl: item.imageUrl,
    author: item.author,
    score: item.score,
    commentsCount: item.commentsCount,
    storyTime: item.storyTime,
    discussionUrl: `https://news.ycombinator.com/item?id=${item.hnId}`,
  };
}
