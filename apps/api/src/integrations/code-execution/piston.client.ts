import { env } from "../../config/env";
import {
  CodeExecutionError,
  type CodeExecutionProvider,
  type CodeExecutionRequest,
  type CodeExecutionResult,
} from "./code-execution-provider";

interface PistonRuntime {
  /** Runtime language id understood by the sandbox. */
  language: string;
  fileName: string;
}

interface PistonStage {
  stdout?: string;
  stderr?: string;
  output?: string;
  code?: number | null;
  signal?: string | null;
}

interface PistonResponse {
  message?: string;
  compile?: PistonStage;
  run?: PistonStage;
}

/**
 * Language slugs seeded in TechDaily mapped to Piston runtimes and file names.
 * SQL is intentionally absent: it is not executable in the sandbox.
 */
const RUNTIMES: Record<string, PistonRuntime> = {
  csharp: { language: "csharp", fileName: "Main.cs" },
  cpp: { language: "c++", fileName: "main.cpp" },
  go: { language: "go", fileName: "main.go" },
  java: { language: "java", fileName: "Main.java" },
  javascript: { language: "javascript", fileName: "main.js" },
  kotlin: { language: "kotlin", fileName: "Main.kt" },
  python: { language: "python", fileName: "main.py" },
  rust: { language: "rust", fileName: "main.rs" },
  typescript: { language: "typescript", fileName: "main.ts" },
};

/** Piston compiles every .java file, so the file must match the public class. */
function javaFileName(code: string): string {
  const match = /public\s+(?:final\s+|abstract\s+)?(?:class|interface|enum)\s+(\w+)/.exec(code);
  return match ? `${match[1]}.java` : "Main.java";
}

function fileNameFor(languageSlug: string, runtime: PistonRuntime, code: string): string {
  return languageSlug === "java" ? javaFileName(code) : runtime.fileName;
}

export class PistonCodeExecutionProvider implements CodeExecutionProvider {
  readonly name = "piston";

  constructor(
    private readonly baseUrl: string,
    private readonly apiKey?: string,
  ) {}

  async execute(request: CodeExecutionRequest): Promise<CodeExecutionResult> {
    const runtime = RUNTIMES[request.languageSlug];
    if (!runtime) {
      throw new CodeExecutionError(
        `Language "${request.languageSlug}" is not supported for execution`,
        false,
      );
    }

    const controller = new AbortController();
    const requestTimeout = setTimeout(
      () => controller.abort(),
      env.CODE_EXECUTION_RUN_TIMEOUT_MS + env.CODE_EXECUTION_COMPILE_TIMEOUT_MS + 5000,
    );

    try {
      const response = await fetch(`${this.baseUrl.replace(/\/$/, "")}/execute`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(this.apiKey ? { Authorization: `Bearer ${this.apiKey}` } : {}),
        },
        body: JSON.stringify({
          language: runtime.language,
          version: "*",
          files: [
            {
              name: fileNameFor(request.languageSlug, runtime, request.code),
              content: request.code,
            },
          ],
          stdin: request.stdin ?? "",
          compile_timeout: env.CODE_EXECUTION_COMPILE_TIMEOUT_MS,
          run_timeout: env.CODE_EXECUTION_RUN_TIMEOUT_MS,
        }),
        signal: controller.signal,
      });

      if (!response.ok) {
        throw new CodeExecutionError(
          `Execution sandbox responded with ${response.status}`,
          response.status >= 500 || response.status === 429,
        );
      }

      const body = (await response.json()) as PistonResponse;
      if (!body.run) {
        throw new CodeExecutionError(body.message ?? "Execution sandbox returned no result");
      }

      return {
        stdout: body.run.stdout ?? "",
        stderr: body.run.stderr ?? "",
        compileOutput: body.compile?.output ?? "",
        exitCode: body.run.code ?? null,
        signal: body.run.signal ?? null,
        status: null,
        timedOut: body.run.signal === "SIGKILL",
      };
    } catch (error) {
      if (error instanceof CodeExecutionError) {
        throw error;
      }
      if (error instanceof Error && error.name === "AbortError") {
        throw new CodeExecutionError("Execution request timed out");
      }
      throw new CodeExecutionError(error instanceof Error ? error.message : "Execution failed");
    } finally {
      clearTimeout(requestTimeout);
    }
  }
}
