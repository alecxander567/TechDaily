import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../src/integrations/code-execution/code-execution.factory", () => ({
  getCodeExecutionProvider: vi.fn(),
}));
vi.mock("../src/modules/programming-languages/programming-languages.repository", () => ({
  programmingLanguagesRepository: { findActiveById: vi.fn() },
}));

import { getCodeExecutionProvider } from "../src/integrations/code-execution/code-execution.factory";
import { CodeExecutionError } from "../src/integrations/code-execution/code-execution-provider";
import { codeExecutionService } from "../src/modules/code-execution/code-execution.service";
import { programmingLanguagesRepository } from "../src/modules/programming-languages/programming-languages.repository";

const input = { languageId: "language-1", code: "print('hi')" };

describe("codeExecutionService", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
  });

  it("rejects an unknown language before calling the sandbox", async () => {
    vi.mocked(programmingLanguagesRepository.findActiveById).mockResolvedValue(null);

    await expect(codeExecutionService.execute(input)).rejects.toMatchObject({
      statusCode: 400,
      code: "INVALID_LANGUAGE",
    });
    expect(getCodeExecutionProvider).not.toHaveBeenCalled();
  });

  it("returns the sandbox result with the language name", async () => {
    vi.mocked(programmingLanguagesRepository.findActiveById).mockResolvedValue({
      id: "language-1",
      name: "Python",
      slug: "python",
    } as never);
    vi.mocked(getCodeExecutionProvider).mockReturnValue({
      name: "fake",
      execute: vi.fn().mockResolvedValue({
        stdout: "hi\n",
        stderr: "",
        compileOutput: "",
        exitCode: 0,
        signal: null,
        timedOut: false,
      }),
    });

    await expect(codeExecutionService.execute(input)).resolves.toMatchObject({
      language: "Python",
      stdout: "hi\n",
      exitCode: 0,
    });
  });

  it("maps an unsupported language to a 400", async () => {
    vi.mocked(programmingLanguagesRepository.findActiveById).mockResolvedValue({
      id: "language-1",
      name: "SQL",
      slug: "sql",
    } as never);
    vi.mocked(getCodeExecutionProvider).mockReturnValue({
      name: "fake",
      execute: vi.fn().mockRejectedValue(new CodeExecutionError("not supported", false)),
    });

    await expect(codeExecutionService.execute(input)).rejects.toMatchObject({
      statusCode: 400,
      code: "LANGUAGE_NOT_EXECUTABLE",
    });
  });

  it("maps a provider outage to a retryable 503", async () => {
    vi.mocked(programmingLanguagesRepository.findActiveById).mockResolvedValue({
      id: "language-1",
      name: "Python",
      slug: "python",
    } as never);
    vi.mocked(getCodeExecutionProvider).mockReturnValue({
      name: "fake",
      execute: vi.fn().mockRejectedValue(new CodeExecutionError("sandbox down")),
    });

    await expect(codeExecutionService.execute(input)).rejects.toMatchObject({
      statusCode: 503,
      code: "CODE_EXECUTION_UNAVAILABLE",
    });
  });
});
