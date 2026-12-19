import "dotenv/config";
import { z } from "zod";

// dotenv reads `KEY=` as an empty string. Treat blank values as unset so an
// optional variable that is present but empty does not fail validation.
const optionalString = z.preprocess(
  (value) => (typeof value === "string" && value.trim() === "" ? undefined : value),
  z.string().min(1).optional(),
);

const envSchema = z.object({
  NODE_ENV: z.enum(["development", "test", "production"]).default("development"),
  PORT: z.coerce.number().int().positive().max(65535).default(3000),

  // Required once Prisma-backed features are implemented. Optional during the
  // foundation phase so the API can start without a configured database.
  DATABASE_URL: optionalString,

  JWT_ACCESS_SECRET: optionalString,
  JWT_REFRESH_SECRET: optionalString,
  ACCESS_TOKEN_TTL: z.string().default("15m"),
  REFRESH_TOKEN_TTL: z.string().default("7d"),

  // AI provider used for generated content. OpenRouter is integrated; the
  // Gemini adapter is reserved for a future provider implementation.
  AI_PROVIDER: z.enum(["gemini", "openrouter"]).default("openrouter"),
  GEMINI_API_KEY: optionalString,
  OPENROUTER_API_KEY: optionalString,
  OPENROUTER_BASE_URL: z.url().default("https://openrouter.ai/api/v1"),
  OPENROUTER_MODEL: z.string().min(1).default("openrouter/auto"),
  CONTENT_TIMEZONE: z.string().default("Asia/Manila"),
  CONTENT_PUBLISH_TIME: z
    .string()
    .regex(/^\d{2}:\d{2}$/, "Expected HH:MM")
    .default("06:00"),

  // Isolated code execution sandbox. Code is never run inside this process.
  // Piston's public API became whitelist-only, so Judge0 CE is the default;
  // both adapters stay available for self-hosted deployments.
  CODE_EXECUTION_PROVIDER: z.enum(["piston", "judge0"]).default("judge0"),
  PISTON_API_URL: z.url().default("https://emkc.org/api/v2/piston"),
  PISTON_API_KEY: optionalString,
  JUDGE0_API_URL: z.url().default("https://ce.judge0.com"),
  JUDGE0_API_KEY: optionalString,
  CODE_EXECUTION_RUN_TIMEOUT_MS: z.coerce.number().int().min(500).max(30000).default(3000),
  CODE_EXECUTION_COMPILE_TIMEOUT_MS: z.coerce.number().int().min(1000).max(60000).default(10000),

  // Public Hacker News endpoints used to build the daily tech news feed.
  HACKER_NEWS_API: z.url().default("https://hacker-news.firebaseio.com/v0/"),
  ALGOLIA_HACKER_NEWS_API: z.url().default("https://hn.algolia.com/api/v1/"),
});

const parsed = envSchema.safeParse(process.env);

if (!parsed.success) {
  console.error("Invalid environment configuration:");
  for (const issue of parsed.error.issues) {
    console.error(`- ${issue.path.join(".") || "(root)"}: ${issue.message}`);
  }
  process.exit(1);
}

export const env = parsed.data;
