import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CodeExecutionError } from "../src/integrations/code-execution/code-execution-provider";
import { PistonCodeExecutionProvider } from "../src/integrations/code-execution/piston.client";

const fetchMock = vi.fn();

function provider(): PistonCodeExecutionProvider {
  return new PistonCodeExecutionProvider("https://sandbox.test/api/v2/piston");
}

function jsonResponse(body: unknown, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body,
  };
}

function firstRequest(): { url: string; body: Record<string, unknown> } {
  const call = fetchMock.mock.calls[0];
  if (!call) {
    throw new Error("fetch was not called");
  }
  return {
    url: String(call[0]),
    body: JSON.parse(String((call[1] as RequestInit | undefined)?.body)),
  };
}

describe("PistonCodeExecutionProvider", () => {
  beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("maps the TechDaily language to a Piston runtime and file", async () => {
    fetchMock.mockResolvedValue(
      jsonResponse({ run: { stdout: "hello\n", stderr: "", code: 0, signal: null } }),
    );

    const result = await provider().execute({
      languageSlug: "python",
      code: "print('hello')",
      stdin: "ignored",
    });

    expect(result).toMatchObject({ stdout: "hello\n", exitCode: 0, timedOut: false });
    const request = firstRequest();
    expect(request.body).toMatchObject({
      language: "python",
      version: "*",
      stdin: "ignored",
      files: [{ name: "main.py", content: "print('hello')" }],
    });
    expect(request.url).toBe("https://sandbox.test/api/v2/piston/execute");
  });

  it("names the Java file after the public class", async () => {
    fetchMock.mockResolvedValue(jsonResponse({ run: { stdout: "", code: 0 } }));

    await provider().execute({
      languageSlug: "java",
      code: "public class Solution { public static void main(String[] args) {} }",
    });

    const body = firstRequest().body;
    expect(body.files).toEqual([{ name: "Solution.java", content: expect.any(String) }]);
  });

  it("returns compiler output and timeout signals", async () => {
    fetchMock.mockResolvedValue(
      jsonResponse({
        compile: { output: "error: missing semicolon" },
        run: { stdout: "", stderr: "", code: null, signal: "SIGKILL" },
      }),
    );

    const result = await provider().execute({
      languageSlug: "cpp",
      code: "int main() { return 0 }",
    });

    expect(result).toMatchObject({
      compileOutput: "error: missing semicolon",
      exitCode: null,
      signal: "SIGKILL",
      timedOut: true,
    });
  });

  it("rejects languages that the sandbox cannot run", async () => {
    await expect(
      provider().execute({ languageSlug: "sql", code: "SELECT 1" }),
    ).rejects.toMatchObject({
      name: "CodeExecutionError",
      retryable: false,
    } satisfies Partial<CodeExecutionError>);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("marks provider failures as retryable", async () => {
    fetchMock.mockResolvedValue(jsonResponse({ message: "down" }, 503));

    await expect(
      provider().execute({ languageSlug: "go", code: "package main" }),
    ).rejects.toMatchObject({
      name: "CodeExecutionError",
      retryable: true,
    } satisfies Partial<CodeExecutionError>);
  });
});
