import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/integrations/ai/ai-provider.factory", () => ({
  getAiProvider: vi.fn(),
}));
vi.mock("../src/modules/challenges/challenges.repository", () => ({
  challengesRepository: {
    findBySourceKey: vi.fn(),
    listActiveLanguages: vi.fn(),
    listRecentTitles: vi.fn(),
    createGenerated: vi.fn(),
  },
}));
// The audit trail is covered by its own tests; here it just runs the generation.
vi.mock("../src/modules/content-generation/generation-audit", () => ({
  runAuditedGeneration: vi.fn(async (_input: unknown, generate: () => Promise<unknown>) =>
    generate(),
  ),
}));

import { getAiProvider } from "../src/integrations/ai/ai-provider.factory";
import { challengeGenerationService } from "../src/modules/challenges/challenge-generation.service";
import { challengesRepository } from "../src/modules/challenges/challenges.repository";
import { calendarDateToUtc } from "../src/shared/utils/date";

const contentDate = calendarDateToUtc("2026-12-16");

function validChallengeJson(): string {
  return JSON.stringify({
    title: "Group Anagrams",
    description: "Group words that are anagrams of each other.",
    difficulty: "MEDIUM",
    category: "Strings",
    requirements: "- Accept a list of words.\n- Return groups of anagrams.",
    examples: 'group(["eat", "tea"]) -> [["eat", "tea"]]',
    referenceSolution: "Group by the sorted characters of each word.",
    hints: ["Anagrams share the same sorted characters.", "Map the sorted word to its group."],
    languageVersions: [
      {
        languageSlug: "java",
        starterCode: "class Solution {\n    // TODO\n}",
        referenceSolution: "class Solution {\n    // grouped\n}",
      },
      {
        languageSlug: "cobol",
        starterCode: "IDENTIFICATION DIVISION. *> TODO",
        referenceSolution: "IDENTIFICATION DIVISION. *> solved",
      },
    ],
  });
}

describe("challengeGenerationService", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
  });

  it("returns the stored challenge for the date without calling the AI", async () => {
    vi.mocked(challengesRepository.findBySourceKey).mockResolvedValue({
      id: "challenge-1",
    } as never);

    const challenge = await challengeGenerationService.ensureForDate(contentDate);

    expect(challenge).toMatchObject({ id: "challenge-1" });
    expect(challengesRepository.findBySourceKey).toHaveBeenCalledWith("ai-daily:2026-12-16");
    expect(getAiProvider).not.toHaveBeenCalled();
  });

  it("generates a challenge and keeps only supported language versions", async () => {
    vi.mocked(challengesRepository.findBySourceKey).mockResolvedValue(null);
    vi.mocked(challengesRepository.listActiveLanguages).mockResolvedValue([
      { id: "lang-java", name: "Java", slug: "java" },
    ] as never);
    vi.mocked(challengesRepository.listRecentTitles).mockResolvedValue([
      { title: "Old challenge" },
    ] as never);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue(validChallengeJson()),
    });
    vi.mocked(challengesRepository.createGenerated).mockResolvedValue({
      id: "challenge-1",
    } as never);

    const challenge = await challengeGenerationService.ensureForDate(contentDate);

    expect(challenge).toMatchObject({ id: "challenge-1" });
    expect(challengesRepository.createGenerated).toHaveBeenCalledWith(
      expect.objectContaining({
        sourceKey: "ai-daily:2026-12-16",
        versions: [expect.objectContaining({ languageId: "lang-java" })],
      }),
    );
  });

  it("fails with a retryable 503 when no generated language is supported", async () => {
    vi.mocked(challengesRepository.findBySourceKey).mockResolvedValue(null);
    vi.mocked(challengesRepository.listActiveLanguages).mockResolvedValue([
      { id: "lang-rust", name: "Rust", slug: "rust" },
    ] as never);
    vi.mocked(challengesRepository.listRecentTitles).mockResolvedValue([]);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue(validChallengeJson()),
    });

    await expect(challengeGenerationService.ensureForDate(contentDate)).rejects.toMatchObject({
      statusCode: 503,
      code: "CHALLENGE_GENERATION_FAILED",
    });
  });

  it("fails with a retryable 503 when the model returns invalid JSON", async () => {
    vi.mocked(challengesRepository.findBySourceKey).mockResolvedValue(null);
    vi.mocked(challengesRepository.listActiveLanguages).mockResolvedValue([]);
    vi.mocked(challengesRepository.listRecentTitles).mockResolvedValue([]);
    vi.mocked(getAiProvider).mockReturnValue({
      name: "fake",
      complete: vi.fn().mockResolvedValue("not json"),
    });

    await expect(challengeGenerationService.ensureForDate(contentDate)).rejects.toMatchObject({
      statusCode: 503,
      code: "CHALLENGE_GENERATION_FAILED",
    });
  });
});
