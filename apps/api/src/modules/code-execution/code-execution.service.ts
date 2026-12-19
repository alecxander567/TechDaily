import { getCodeExecutionProvider } from "../../integrations/code-execution/code-execution.factory";
import { CodeExecutionError } from "../../integrations/code-execution/code-execution-provider";
import { AppError } from "../../shared/errors/app-error";
import { programmingLanguagesRepository } from "../programming-languages/programming-languages.repository";
import type { ExecuteCodeInput } from "./code-execution.schema";

export const codeExecutionService = {
  /**
   * Runs submitted code in the configured isolated sandbox. The API process
   * only orchestrates the request; it never evaluates the code itself.
   */
  async execute(input: ExecuteCodeInput) {
    const language = await programmingLanguagesRepository.findActiveById(input.languageId);
    if (!language) {
      throw new AppError(
        400,
        "INVALID_LANGUAGE",
        "The selected programming language is not available",
      );
    }

    try {
      const result = await getCodeExecutionProvider().execute({
        languageSlug: language.slug,
        code: input.code,
        stdin: input.stdin,
      });
      return { language: language.name, ...result };
    } catch (error) {
      if (error instanceof CodeExecutionError && !error.retryable) {
        throw new AppError(
          400,
          "LANGUAGE_NOT_EXECUTABLE",
          `${language.name} cannot be executed in the sandbox`,
        );
      }
      console.warn(
        "Code execution failed:",
        error instanceof Error ? error.message : String(error),
      );
      throw new AppError(
        503,
        "CODE_EXECUTION_UNAVAILABLE",
        "Code execution is temporarily unavailable. Please try again.",
      );
    }
  },
};
