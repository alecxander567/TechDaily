import { describe, expect, it, vi } from "vitest";
import { withBoundedRetry } from "../src/modules/content-generation/generation-retry";

describe("withBoundedRetry", () => {
  it("does not retry a successful operation", async () => {
    const operation = vi.fn().mockResolvedValue("ok");

    await expect(withBoundedRetry(operation)).resolves.toBe("ok");
    expect(operation).toHaveBeenCalledTimes(1);
  });

  it("retries once after a transient failure", async () => {
    const operation = vi
      .fn()
      .mockRejectedValueOnce(new Error("provider hiccup"))
      .mockResolvedValueOnce("ok");

    await expect(withBoundedRetry(operation)).resolves.toBe("ok");
    expect(operation).toHaveBeenCalledTimes(2);
  });

  it("gives up after the attempt limit", async () => {
    const operation = vi.fn().mockRejectedValue(new Error("still failing"));

    await expect(withBoundedRetry(operation, 3)).rejects.toThrow("still failing");
    expect(operation).toHaveBeenCalledTimes(3);
  });
});
