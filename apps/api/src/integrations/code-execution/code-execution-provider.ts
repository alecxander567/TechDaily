/**
 * Contract for an isolated code execution sandbox. Implementations must never
 * run submitted code inside the API process; they delegate to a separate,
 * resource-limited runtime.
 */
export interface CodeExecutionRequest {
  /** TechDaily programming-language slug, for example "python". */
  languageSlug: string;
  code: string;
  stdin?: string;
}

export interface CodeExecutionResult {
  stdout: string;
  stderr: string;
  /** Compiler output, empty for interpreted languages. */
  compileOutput: string;
  exitCode: number | null;
  signal: string | null;
  /** Human-readable sandbox status (for example "Accepted"), when provided. */
  status: string | null;
  timedOut: boolean;
}

export interface CodeExecutionProvider {
  readonly name: string;
  execute(request: CodeExecutionRequest): Promise<CodeExecutionResult>;
}

/**
 * Raised when the sandbox cannot produce a result. `retryable` separates a
 * transient provider outage from a permanent problem such as an unsupported
 * language, so the service can map them to different HTTP errors.
 */
export class CodeExecutionError extends Error {
  constructor(
    message: string,
    readonly retryable: boolean = true,
  ) {
    super(message);
    this.name = "CodeExecutionError";
  }
}
