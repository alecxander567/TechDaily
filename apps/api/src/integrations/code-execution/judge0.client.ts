import { env } from "../../config/env";
import {
  CodeExecutionError,
  type CodeExecutionProvider,
  type CodeExecutionRequest,
  type CodeExecutionResult,
} from "./code-execution-provider";

interface Judge0Language {
  id: number;
  name: string;
}

interface Judge0Status {
  id?: number;
  description?: string;
}

interface Judge0Submission {
  stdout?: string | null;
  stderr?: string | null;
  compile_output?: string | null;
  message?: string | null;
  exit_code?: number | null;
  status?: Judge0Status;
}

/** Judge0 status id for "Time Limit Exceeded". */
const STATUS_TIME_LIMIT_EXCEEDED = 5;

/**
 * Language names differ between Judge0 deployments, so runtimes are resolved
 * from the instance's own /languages list and the newest matching version wins.
 */
const LANGUAGE_PATTERNS: Record<string, RegExp> = {
  csharp: /^C# \(/,
  cpp: /^C\+\+ \(/,
  go: /^Go \(/,
  java: /^Java \(JDK/,
  javascript: /^JavaScript \(Node/,
  kotlin: /^Kotlin/,
  python: /^Python \(3\./,
  rust: /^Rust/,
  typescript: /^TypeScript/,
};

const TOP_LEVEL_TYPE =
  /\b(?:public\s+)?(?:final\s+|abstract\s+|sealed\s+|non-sealed\s+)*(?:class|interface|enum|record)\s+(\w+)/;

/**
 * Judge0 compiles Java as Main.java and runs the Main class. Starter code whose
 * entry type has another name would fail to compile (public name mismatch) or
 * run ("could not find main class"), so the first top-level type and its
 * references are renamed to Main before submission.
 */
export function normalizeJavaSource(code: string): string {
  const match = TOP_LEVEL_TYPE.exec(code);
  const name = match?.[1];
  if (!name || name === "Main") {
    return code;
  }
  return code.replace(new RegExp(`\\b${name}\\b`, "g"), "Main");
}

function versionOf(name: string): number[] {
  const match = /(\d+(?:\.\d+)+)/.exec(name);
  return match?.[1] ? match[1].split(".").map(Number) : [];
}

function compareVersions(left: number[], right: number[]): number {
  const length = Math.max(left.length, right.length);
  for (let index = 0; index < length; index += 1) {
    const difference = (left[index] ?? 0) - (right[index] ?? 0);
    if (difference !== 0) {
      return difference;
    }
  }
  return 0;
}

export class Judge0CodeExecutionProvider implements CodeExecutionProvider {
  readonly name = "judge0";

  private languageIds: Map<string, number> | null = null;

  constructor(
    private readonly baseUrl: string,
    private readonly apiKey?: string,
  ) {}

  async execute(request: CodeExecutionRequest): Promise<CodeExecutionResult> {
    const languageId = await this.resolveLanguageId(request.languageSlug);

    const controller = new AbortController();
    const requestTimeout = setTimeout(
      () => controller.abort(),
      env.CODE_EXECUTION_RUN_TIMEOUT_MS + env.CODE_EXECUTION_COMPILE_TIMEOUT_MS + 5000,
    );

    try {
      const response = await fetch(
        `${this.baseUrl.replace(/\/$/, "")}/submissions?base64_encoded=false&wait=true`,
        {
          method: "POST",
          headers: this.headers(),
          body: JSON.stringify({
            source_code:
              request.languageSlug === "java"
                ? normalizeJavaSource(request.code)
                : request.code,
            language_id: languageId,
            stdin: request.stdin ?? "",
            cpu_time_limit: env.CODE_EXECUTION_RUN_TIMEOUT_MS / 1000,
            wall_time_limit: env.CODE_EXECUTION_RUN_TIMEOUT_MS / 1000 + 2,
          }),
          signal: controller.signal,
        },
      );

      if (!response.ok) {
        throw new CodeExecutionError(
          `Execution sandbox responded with ${response.status}`,
          response.status >= 500 || response.status === 429,
        );
      }

      const body = (await response.json()) as Judge0Submission;
      const statusId = body.status?.id;
      // Judge0 uses `message` for runtime errors as well as transport problems;
      // it is part of the result, not a provider failure.
      return {
        stdout: body.stdout ?? "",
        stderr: body.stderr ?? body.message ?? "",
        compileOutput: body.compile_output ?? "",
        exitCode: body.exit_code ?? null,
        signal: null,
        status: body.status?.description ?? null,
        timedOut: statusId === STATUS_TIME_LIMIT_EXCEEDED,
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

  private headers(): Record<string, string> {
    return {
      "Content-Type": "application/json",
      ...(this.apiKey ? { "X-Auth-Token": this.apiKey } : {}),
    };
  }

  private async resolveLanguageId(slug: string): Promise<number> {
    const pattern = LANGUAGE_PATTERNS[slug];
    if (!pattern) {
      throw new CodeExecutionError(`Language "${slug}" is not supported for execution`, false);
    }

    if (!this.languageIds) {
      this.languageIds = await this.loadLanguageIds();
    }
    const languageId = this.languageIds.get(slug);
    if (languageId === undefined) {
      throw new CodeExecutionError(`The sandbox has no runtime for "${slug}"`, false);
    }
    return languageId;
  }

  private async loadLanguageIds(): Promise<Map<string, number>> {
    let languages: Judge0Language[];
    try {
      const response = await fetch(`${this.baseUrl.replace(/\/$/, "")}/languages`, {
        headers: this.headers(),
      });
      if (!response.ok) {
        throw new CodeExecutionError(`Sandbox languages responded with ${response.status}`);
      }
      languages = (await response.json()) as Judge0Language[];
    } catch (error) {
      if (error instanceof CodeExecutionError) {
        throw error;
      }
      throw new CodeExecutionError(
        error instanceof Error ? error.message : "Could not load sandbox runtimes",
      );
    }

    const resolved = new Map<string, number>();
    for (const [slug, pattern] of Object.entries(LANGUAGE_PATTERNS)) {
      const best = languages
        .filter((language) => pattern.test(language.name))
        .sort((left, right) => compareVersions(versionOf(right.name), versionOf(left.name)))[0];
      if (best) {
        resolved.set(slug, best.id);
      }
    }
    return resolved;
  }
}
