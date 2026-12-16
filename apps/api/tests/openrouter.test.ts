import { afterEach, describe, expect, it, vi } from "vitest";
import { OpenRouterProvider } from "../src/integrations/ai/openrouter.client";

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

describe("OpenRouterProvider", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("posts a chat completion and returns the message content", async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValue(jsonResponse({ choices: [{ message: { content: "generated" } }] }));
    vi.stubGlobal("fetch", fetchMock);

    const provider = new OpenRouterProvider(
      "test-key",
      "https://openrouter.ai/api/v1",
      "test/model",
    );
    const content = await provider.complete([{ role: "user", content: "hello" }], {
      temperature: 0.2,
      maxTokens: 50,
    });

    expect(content).toBe("generated");
    const call = fetchMock.mock.calls.at(0);
    if (!call) {
      throw new Error("fetch was not called");
    }
    const [url, init] = call as [URL, RequestInit];
    expect(String(url)).toBe("https://openrouter.ai/api/v1/chat/completions");
    expect((init.headers as Record<string, string>).Authorization).toBe("Bearer test-key");
    expect(JSON.parse(String(init.body))).toMatchObject({
      model: "test/model",
      messages: [{ role: "user", content: "hello" }],
      temperature: 0.2,
      max_tokens: 50,
    });
  });

  it("throws when the provider responds with an error status", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse({}, 429)));
    const provider = new OpenRouterProvider("key", "https://openrouter.ai/api/v1", "model");

    await expect(provider.complete([{ role: "user", content: "hi" }])).rejects.toThrow(/429/);
  });

  it("throws when the response has no content", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse({ choices: [] })));
    const provider = new OpenRouterProvider("key", "https://openrouter.ai/api/v1", "model");

    await expect(provider.complete([{ role: "user", content: "hi" }])).rejects.toThrow(
      /empty response/,
    );
  });
});
