import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/integrations/ai/ai-provider.factory", () => ({
  getAiProvider: vi.fn(),
}));
vi.mock("../src/modules/insights/insights.repository", () => ({
  insightsRepository: {
    findBySourceKey: vi.fn(),
    listRecentCoverage: vi.fn(),
    upsertCategory: vi.fn(),
    createGenerated: vi.fn(),
  },
}));

import { getAiProvider } from "../src/integrations/ai/ai-provider.factory";
import { insightGenerationService } from "../src/modules/insights/insight-generation.service";
import { insightsRepository } from "../src/modules/insights/insights.repository";

function validInsightJson(): string {
  return JSON.stringify({
    title: "Understanding idempotency keys",
    categorySlug: "software-engineering",
    introduction:
      "An idempotency key lets a client retry a request without repeating its effect. It matters whenever a timeout hides whether a write happened.",
    body: "A client generates a unique key for each logical operation and sends it with every retry. The server stores the key with the first result and returns that result for later requests with the same key. This turns an ambiguous retry into a safe one. Keys should be scoped to a user or account and expire eventually so storage stays bounded.",
    practicalExample:
      "POST /payments with Idempotency-Key: 7f6c. The first call charges once; a retried call returns the stored receipt.",
    realWorldApplication:
      "Payment APIs, message queues, and mobile apps that retry uploads after a flaky connection.",
    keyTakeaway: "Retries are only safe when the server can recognize a repeated operation.",
  });
}

const contentDate = new Date("2026-12-18T00:00:00.000Z");

describe("insightGenerationService", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
    vi.mocked(insightsRepository.listRecentCoverage).mockResolvedValue([]);
  });

  it("returns the stored insight without calling the AI provider", async () => {
    vi.mocked(insightsRepository.findBySourceKey).mockResolvedValue({
      id: "insight-1",
    } as never);

    const insight = await insightGenerationService.ensureForDate(contentDate);

    expect(insight).toMatchObject({ id: "insight-1" });
    expect(getAiProvider).not.toHaveBeenCalled();
  });

  it("generates, validates, and stores an insight on first request", async () => {
    vi.mocked(insightsRepository.findBySourceKey).mockResolvedValue(null);
    vi.mocked(insightsRepository.upsertCategory).mockResolvedValue({
      id: "category-1",
    } as never);
    vi.mocked(insightsRepository.createGenerated).mockResolvedValue({
      id: "insight-1",
    } as never);
    const complete = vi.fn().mockResolvedValue(validInsightJson());
    vi.mocked(getAiProvider).mockReturnValue({ name: "fake", complete });

    await insightGenerationService.ensureForDate(contentDate);

    expect(complete).toHaveBeenCalledTimes(1);
    expect(insightsRepository.upsertCategory).toHaveBeenCalledWith(
      "software-engineering",
      "Software Engineering",
      expect.any(String),
    );
    expect(insightsRepository.createGenerated).toHaveBeenCalledWith(
      expect.objectContaining({
        categoryId: "category-1",
        sourceKey: "ai-daily:2026-12-18",
        estimatedReadMinutes: expect.any(Number),
      }),
    );
  });

  it("maps provider and validation failures to a retryable 503", async () => {
    vi.mocked(insightsRepository.findBySourceKey).mockResolvedValue(null);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue("this is not json"),
    });

    await expect(insightGenerationService.ensureForDate(contentDate)).rejects.toMatchObject({
      statusCode: 503,
      code: "INSIGHT_GENERATION_FAILED",
    });
    expect(insightsRepository.createGenerated).not.toHaveBeenCalled();
  });
});
