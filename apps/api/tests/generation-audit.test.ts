import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/modules/content-generation/generation-run.repository", () => ({
  generationRunRepository: {
    start: vi.fn(),
    succeed: vi.fn(),
    fail: vi.fn(),
  },
}));

import { runAuditedGeneration } from "../src/modules/content-generation/generation-audit";
import { generationRunRepository } from "../src/modules/content-generation/generation-run.repository";

const auditInput = {
  contentDate: new Date("2026-12-18T00:00:00.000Z"),
  contentType: "INSIGHT" as const,
  promptVersion: 1,
};

describe("runAuditedGeneration", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(generationRunRepository.start).mockResolvedValue({ id: "run-1" } as never);
  });

  it("records a successful run", async () => {
    const result = await runAuditedGeneration(auditInput, async () => "content");

    expect(result).toBe("content");
    expect(generationRunRepository.start).toHaveBeenCalledWith(
      expect.objectContaining({ contentType: "INSIGHT", promptVersion: 1 }),
    );
    expect(generationRunRepository.succeed).toHaveBeenCalledWith("run-1");
    expect(generationRunRepository.fail).not.toHaveBeenCalled();
  });

  it("records a failed run and rethrows after retrying", async () => {
    const generate = vi.fn().mockRejectedValue(new Error("provider down"));

    await expect(runAuditedGeneration(auditInput, generate)).rejects.toThrow("provider down");

    expect(generate).toHaveBeenCalledTimes(2);
    expect(generationRunRepository.fail).toHaveBeenCalledWith("run-1", "provider down");
    expect(generationRunRepository.succeed).not.toHaveBeenCalled();
  });
});
