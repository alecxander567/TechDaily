import { prisma } from "../../database/prisma";
import type { HackerNewsStory } from "../../integrations/hacker-news/hacker-news.client";

export const newsRepository = {
  findByDate(contentDate: Date) {
    return prisma.techNewsItem.findMany({
      where: { contentDate },
      orderBy: { rank: "asc" },
    });
  },

  saveForDate(contentDate: Date, stories: HackerNewsStory[]) {
    return prisma.techNewsItem.createMany({
      data: stories.map((story, index) => ({
        contentDate,
        hnId: story.hnId,
        rank: index + 1,
        title: story.title,
        url: story.url,
        imageUrl: story.imageUrl ?? null,
        author: story.author,
        score: story.score,
        commentsCount: story.commentsCount,
        storyTime: story.storyTime,
      })),
      // A concurrent request may have cached the same stories already.
      skipDuplicates: true,
    });
  },
};
