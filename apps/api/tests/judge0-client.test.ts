import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  Judge0CodeExecutionProvider,
  normalizeJavaSource,
} from "../src/integrations/code-execution/judge0.client";

const fetchMock = vi.fn();

function provider(): Judge0CodeExecutionProvider {
  return new Judge0CodeExecutionProvider("https://sandbox.test");
}

function jsonResponse(body: unknown, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body,
  };
}

const LANGUAGES = [
  { id: 71, name: "Python (3.8.1)" },
  { id: 113, name: "Python (3.14.0)" },
  { id: 91, name: "Java (JDK 17.0.6)" },
  { id: 91, name: "JavaFX (JDK 17.0.6)" },
];

function submissionBody(index = 1): Record<string, unknown> {
  const call = fetchMock.mock.calls[index];
  if (!call) {
    throw new Error(`fetch call ${index} is missing`);
  }
  return JSON.parse(String((call[1] as RequestInit | undefined)?.body));
}

function submissionUrl(index = 1): string {
  const call = fetchMock.mock.calls[index];
  return call ? String(call[0]) : "";
}

describe("Judge0CodeExecutionProvider", () => {
  beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("resolves the newest runtime and maps the submission result", async () => {
    fetchMock.mockResolvedValueOnce(jsonResponse(LANGUAGES)).mockResolvedValueOnce(
      jsonResponse({
        stdout: "3\n",
        stderr: null,
        compile_output: null,
        exit_code: 0,
        status: { id: 3, description: "Accepted" },
      }),
    );

    const result = await provider().execute({ languageSlug: "python", code: "print(3)" });

    expect(result).toMatchObject({
      stdout: "3\n",
      exitCode: 0,
      status: "Accepted",
      timedOut: false,
    });
    const submission = submissionBody();
    expect(submission).toMatchObject({ language_id: 113, source_code: "print(3)" });
    expect(submissionUrl()).toContain("/submissions?base64_encoded=false&wait=true");
  });

  it("does not match JavaFX when resolving Java", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(jsonResponse({ exit_code: 0, status: { id: 3 } }));

    await provider().execute({ languageSlug: "java", code: "class Main {}" });

    const submission = submissionBody();
    expect(submission.language_id).toBe(91);
  });

  it("renames the Java entry type to Main so Main.java compiles and runs", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(jsonResponse({ exit_code: 0, status: { id: 3 } }));

    await provider().execute({
      languageSlug: "java",
      code: "public class Solution {\n  public static void main(String[] args) {}\n}",
    });

    const source = String(submissionBody().source_code);
    expect(source).toContain("public class Main");
    expect(source).not.toContain("Solution");
  });

  it("treats a runtime error message as part of the result", async () => {
    fetchMock.mockResolvedValueOnce(jsonResponse(LANGUAGES)).mockResolvedValueOnce(
      jsonResponse({
        stdout: null,
        stderr: null,
        message: "Exited with error status 1",
        exit_code: 1,
        status: { id: 11, description: "Runtime Error (NZEC)" },
      }),
    );

    const result = await provider().execute({
      languageSlug: "python",
      code: "raise SystemExit(1)",
    });

    expect(result).toMatchObject({
      stderr: "Exited with error status 1",
      exitCode: 1,
      status: "Runtime Error (NZEC)",
      timedOut: false,
    });
  });

  it("flags time limit exceeded", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(
        jsonResponse({ exit_code: null, status: { id: 5, description: "Time Limit Exceeded" } }),
      );

    const result = await provider().execute({ languageSlug: "python", code: "while True: pass" });

    expect(result.timedOut).toBe(true);
    expect(result.status).toBe("Time Limit Exceeded");
  });

  it("rejects languages the sandbox cannot run", async () => {
    await expect(
      provider().execute({ languageSlug: "sql", code: "SELECT 1" }),
    ).rejects.toMatchObject({
      name: "CodeExecutionError",
      retryable: false,
    });
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("marks sandbox failures as retryable", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(jsonResponse({ message: "down" }, 503))
      .mockResolvedValueOnce(jsonResponse({ message: "down" }, 503));

    await expect(
      provider().execute({ languageSlug: "python", code: "print(1)" }),
    ).rejects.toMatchObject({ name: "CodeExecutionError", retryable: true });
    expect(fetchMock).toHaveBeenCalledTimes(3);
  });

  it("retries a transient sandbox failure once", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(jsonResponse({ message: "bad gateway" }, 502))
      .mockResolvedValueOnce(
        jsonResponse({ stdout: "ok\n", exit_code: 0, status: { id: 3, description: "Accepted" } }),
      );

    const result = await provider().execute({ languageSlug: "python", code: "print('ok')" });

    expect(result.stdout).toBe("ok\n");
    expect(fetchMock).toHaveBeenCalledTimes(3);
  });

  it("does not retry a client error", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(LANGUAGES))
      .mockResolvedValueOnce(jsonResponse({ message: "invalid language" }, 400));

    await expect(
      provider().execute({ languageSlug: "python", code: "print(1)" }),
    ).rejects.toMatchObject({ name: "CodeExecutionError", retryable: false });
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });
});

describe("normalizeJavaSource", () => {
  it("ignores a class name mentioned in a comment", () => {
    const source = normalizeJavaSource(
      "// Given a class Employee, return its salary\n" +
        "public class Solution {\n  public static void main(String[] args) {}\n}",
    );

    expect(source).toContain("public class Main");
    expect(source).toContain("class Employee");
  });

  it("keeps string literals unchanged", () => {
    const source = normalizeJavaSource(
      'public class Solution {\n' +
        '  public static void main(String[] args) { System.out.println("Solution"); }\n}',
    );

    expect(source).toContain("public class Main");
    expect(source).toContain('"Solution"');
  });

  it("renames the public type even when a helper class comes first", () => {
    const source = normalizeJavaSource(
      "class Node { int value; }\n" +
        "public class Solution {\n  public static void main(String[] args) {}\n}",
    );

    expect(source).toContain("public class Main");
    expect(source).toContain("class Node");
    expect(source).not.toContain("public class Solution");
  });

  it("renames the type holding main when nothing is public", () => {
    const source = normalizeJavaSource(
      "class Helper {}\nclass Solution {\n  public static void main(String[] args) {}\n}",
    );

    expect(source).toContain("class Helper");
    expect(source).toContain("class Main");
  });
});
