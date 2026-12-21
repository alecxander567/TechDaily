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

/** One retry for a transient sandbox answer, after a short pause. */
const SUBMISSION_ATTEMPTS = 2;
const RETRY_DELAY_MS = 500;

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
  /\b(?:(public)\s+)?(?:final\s+|abstract\s+|sealed\s+|non-sealed\s+)*(?:class|interface|enum|record)\s+(\w+)/;

const JAVA_MAIN = /\bstatic\s+void\s+main\s*\(/;

/**
 * Marks which characters are code (true) and which belong to comments or
 * string/char literals (false). Java text blocks are handled too. Keeping the
 * same length lets callers map positions back to the original source.
 */
function codeMask(code: string): boolean[] {
  const mask = new Array<boolean>(code.length).fill(true);
  let index = 0;

  const skip = (length: number) => {
    for (let offset = 0; offset < length && index < code.length; offset += 1) {
      mask[index] = false;
      index += 1;
    }
  };

  while (index < code.length) {
    const char = code[index];
    if (char === "/" && code[index + 1] === "/") {
      while (index < code.length && code[index] !== "\n") skip(1);
    } else if (char === "/" && code[index + 1] === "*") {
      skip(2);
      while (index < code.length && !(code[index] === "*" && code[index + 1] === "/")) {
        skip(1);
      }
      skip(2);
    } else if (char === '"' && code.slice(index, index + 3) === '"""') {
      skip(3);
      while (index < code.length && code.slice(index, index + 3) !== '"""') {
        skip(1);
      }
      skip(3);
    } else if (char === '"' || char === "'") {
      const quote = char;
      skip(1);
      while (index < code.length && code[index] !== quote) {
        skip(code[index] === "\\" ? 2 : 1);
      }
      skip(1);
    } else {
      index += 1;
    }
  }
  return mask;
}

interface JavaType {
  name: string;
  index: number;
  isPublic: boolean;
}

/** Top-level type declarations, found only in real code at brace depth zero. */
function topLevelTypes(code: string, mask: boolean[]): JavaType[] {
  const masked = code
    .split("")
    .map((char, index) => (mask[index] || char === "\n" ? char : " "))
    .join("");

  const types: JavaType[] = [];
  const pattern = new RegExp(TOP_LEVEL_TYPE.source, "g");
  let depth = 0;
  let scanned = 0;
  let match: RegExpExecArray | null;

  while ((match = pattern.exec(masked)) !== null) {
    for (; scanned < match.index; scanned += 1) {
      if (masked[scanned] === "{") depth += 1;
      else if (masked[scanned] === "}") depth -= 1;
    }
    if (depth === 0) {
      types.push({ name: match[2] ?? "", index: match.index, isPublic: match[1] !== undefined });
    }
  }
  return types;
}

/**
 * Judge0 compiles Java as Main.java and runs the Main class. The type to
 * rename is the public one when present (Java requires a public type to match
 * the file name), otherwise the type that declares main, otherwise the first
 * top-level type. Only real code occurrences are renamed, so comments and
 * string literals that mention the name stay untouched.
 */
export function normalizeJavaSource(code: string): string {
  const mask = codeMask(code);
  const types = topLevelTypes(code, mask);
  if (types.length === 0) {
    return code;
  }

  const target =
    types.find((type) => type.isPublic) ??
    types.find((type, position) => {
      const end = position + 1 < types.length ? types[position + 1]!.index : code.length;
      return JAVA_MAIN.test(code.slice(type.index, end));
    }) ??
    types[0]!;

  if (!target.name || target.name === "Main") {
    return code;
  }

  const pattern = new RegExp(`\\b${target.name}\\b`, "g");
  let result = "";
  let start = 0;
  while (start < code.length) {
    const inCode = mask[start];
    let end = start;
    while (end < code.length && mask[end] === inCode) end += 1;
    const segment = code.slice(start, end);
    result += inCode ? segment.replace(pattern, "Main") : segment;
    start = end;
  }
  return result;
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
    const controller = new AbortController();
    const requestTimeout = setTimeout(
      () => controller.abort(),
      env.CODE_EXECUTION_RUN_TIMEOUT_MS + env.CODE_EXECUTION_COMPILE_TIMEOUT_MS + 5000,
    );

    try {
      const languageId = await this.resolveLanguageId(request.languageSlug, controller.signal);

      const response = await this.postSubmission(
        {
          source_code:
            request.languageSlug === "java"
              ? normalizeJavaSource(request.code)
              : request.code,
          language_id: languageId,
          stdin: request.stdin ?? "",
          cpu_time_limit: env.CODE_EXECUTION_RUN_TIMEOUT_MS / 1000,
          wall_time_limit: env.CODE_EXECUTION_RUN_TIMEOUT_MS / 1000 + 2,
        },
        controller.signal,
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

  /**
   * Posts a submission, retrying once on a transient sandbox answer (429 or a
   * 5xx such as the shared CE instance's occasional 502). Client errors and an
   * aborted request are returned immediately: retrying them cannot help.
   */
  private async postSubmission(
    body: Record<string, unknown>,
    signal: AbortSignal,
  ): Promise<Response> {
    const url = `${this.baseUrl.replace(/\/$/, "")}/submissions?base64_encoded=false&wait=true`;
    for (let attempt = 1; ; attempt += 1) {
      const response = await fetch(url, {
        method: "POST",
        headers: this.headers(),
        body: JSON.stringify(body),
        signal,
      });
      const transient = response.status === 429 || response.status >= 500;
      if (!transient || attempt >= SUBMISSION_ATTEMPTS || signal.aborted) {
        return response;
      }
      await new Promise((resolve) => setTimeout(resolve, RETRY_DELAY_MS * attempt));
    }
  }

  private async resolveLanguageId(slug: string, signal: AbortSignal): Promise<number> {
    const pattern = LANGUAGE_PATTERNS[slug];
    if (!pattern) {
      throw new CodeExecutionError(`Language "${slug}" is not supported for execution`, false);
    }

    if (!this.languageIds) {
      this.languageIds = await this.loadLanguageIds(signal);
    }
    const languageId = this.languageIds.get(slug);
    if (languageId === undefined) {
      throw new CodeExecutionError(`The sandbox has no runtime for "${slug}"`, false);
    }
    return languageId;
  }

  private async loadLanguageIds(signal: AbortSignal): Promise<Map<string, number>> {
    let languages: Judge0Language[];
    try {
      const response = await fetch(`${this.baseUrl.replace(/\/$/, "")}/languages`, {
        headers: this.headers(),
        signal,
      });
      if (!response.ok) {
        throw new CodeExecutionError(`Sandbox languages responded with ${response.status}`);
      }
      languages = (await response.json()) as Judge0Language[];
    } catch (error) {
      if (error instanceof CodeExecutionError) {
        throw error;
      }
      if (error instanceof Error && error.name === "AbortError") {
        throw new CodeExecutionError("Sandbox languages request timed out");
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
