import { env } from "../../config/env";
import { Judge0CodeExecutionProvider } from "./judge0.client";
import { PistonCodeExecutionProvider } from "./piston.client";
import type { CodeExecutionProvider } from "./code-execution-provider";

let provider: CodeExecutionProvider | null = null;

/**
 * Returns the configured sandbox adapter. Adding another provider means
 * extending CODE_EXECUTION_PROVIDER and instantiating it here.
 */
export function getCodeExecutionProvider(): CodeExecutionProvider {
  if (!provider) {
    provider =
      env.CODE_EXECUTION_PROVIDER === "piston"
        ? new PistonCodeExecutionProvider(env.PISTON_API_URL, env.PISTON_API_KEY)
        : new Judge0CodeExecutionProvider(env.JUDGE0_API_URL, env.JUDGE0_API_KEY);
  }
  return provider;
}
