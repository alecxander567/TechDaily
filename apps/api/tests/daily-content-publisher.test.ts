import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/modules/challenges/challenge-generation.service", () => ({
  challengeGenerationService: { ensureForDate: vi.fn() },
}));
vi.mock("../src/modules/insights/insight-generation.service", () => ({
  insightGenerationService: { ensureForDate: vi.fn() },
}));
vi.mock("../src/modules/news/news.service", () => ({
  newsService: { prewarmForDate: vi.fn() },
}));
vi.mock("../src/modules/daily-content/daily-content.repository", () => ({
  dailyContentRepository: {
    findByDate: vi.fn(),
    upsert: vi.fn(),
  },
}));

import { env } from "../src/config/env";
import { dailyContentPublisher } from "../src/modules/daily-content/daily-content.publisher";
import { dailyContentRepository } from "../src/modules/daily-content/daily-content.repository";
import { challengeGenerationService } from "../src/modules/challenges/challenge-generation.service";
import { insightGenerationService } from "../src/modules/insights/insight-generation.service";
import { newsService } from "../src/modules/news/news.service";

const contentDate = new Date("2026-12-18T00:00:00.000Z");
const now = new Date("2026-12-18T22:01:00.000Z");

describe("dailyContentPublisher", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(newsService.prewarmForDate).mockResolvedValue("fetched");
    vi.mocked(dailyContentRepository.upsert).mockResolvedValue({} as never);
  });

  it("generates both parts and publishes the day", async () => {
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue(null);
    vi.mocked(challengeGenerationService.ensureForDate).mockResolvedValue({
      id: "challenge-1",
    } as never);
    vi.mocked(insightGenerationService.ensureForDate).mockResolvedValue({
      id: "insight-1",
    } as never);

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(result).toMatchObject({
      contentDate: "2026-12-18",
      status: "PUBLISHED",
      challenge: "created",
      insight: "created",
      news: "fetched",
    });
    expect(dailyContentRepository.upsert).toHaveBeenCalledWith({
      contentDate,
      timezonePolicy: env.CONTENT_TIMEZONE,
      status: "PUBLISHED",
      challengeId: "challenge-1",
      insightId: "insight-1",
      publishedAt: now,
    });
  });

  it("does nothing but pre-warm news when the day is already published", async () => {
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue({
      status: "PUBLISHED",
      challengeId: "challenge-1",
      insightId: "insight-1",
      publishedAt: now,
    } as never);

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(result.status).toBe("ALREADY_PUBLISHED");
    expect(challengeGenerationService.ensureForDate).not.toHaveBeenCalled();
    expect(insightGenerationService.ensureForDate).not.toHaveBeenCalled();
    expect(dailyContentRepository.upsert).not.toHaveBeenCalled();
    expect(newsService.prewarmForDate).toHaveBeenCalledWith(contentDate);
  });

  it("reuses a saved challenge and only generates the missing insight", async () => {
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue({
      status: "DRAFT",
      challengeId: "challenge-1",
      insightId: null,
      publishedAt: null,
    } as never);
    vi.mocked(insightGenerationService.ensureForDate).mockResolvedValue({
      id: "insight-1",
    } as never);

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(challengeGenerationService.ensureForDate).not.toHaveBeenCalled();
    expect(result).toMatchObject({ status: "PUBLISHED", challenge: "existing" });
    expect(dailyContentRepository.upsert).toHaveBeenCalledWith(
      expect.objectContaining({ challengeId: "challenge-1", insightId: "insight-1" }),
    );
  });

  it("records a failed day when a part cannot be generated", async () => {
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue(null);
    vi.mocked(challengeGenerationService.ensureForDate).mockResolvedValue({
      id: "challenge-1",
    } as never);
    vi.mocked(insightGenerationService.ensureForDate).mockRejectedValue(new Error("provider down"));

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(result.status).toBe("FAILED");
    expect(result.insight).toBe("failed");
    expect(result.errors).toHaveLength(1);
    expect(dailyContentRepository.upsert).toHaveBeenCalledWith({
      contentDate,
      timezonePolicy: env.CONTENT_TIMEZONE,
      status: "FAILED",
      challengeId: "challenge-1",
      insightId: null,
      publishedAt: null,
    });
  });

  it("never downgrades a day that is already live", async () => {
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue({
      status: "PUBLISHED",
      challengeId: "challenge-1",
      insightId: null,
      publishedAt: now,
    } as never);
    vi.mocked(insightGenerationService.ensureForDate).mockRejectedValue(new Error("provider down"));

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(result.status).toBe("FAILED");
    expect(dailyContentRepository.upsert).not.toHaveBeenCalled();
  });

  it("keeps the published day when news pre-warming fails", async () => {
    vi.mocked(newsService.prewarmForDate).mockResolvedValue("failed");
    vi.mocked(dailyContentRepository.findByDate).mockResolvedValue(null);
    vi.mocked(challengeGenerationService.ensureForDate).mockResolvedValue({
      id: "challenge-1",
    } as never);
    vi.mocked(insightGenerationService.ensureForDate).mockResolvedValue({
      id: "insight-1",
    } as never);

    const result = await dailyContentPublisher.publishForDate(contentDate, now);

    expect(result).toMatchObject({ status: "PUBLISHED", news: "failed" });
  });
});
