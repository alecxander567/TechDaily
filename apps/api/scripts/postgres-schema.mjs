// Generates the PostgreSQL variant of prisma/schema.prisma.
//
// `schema.prisma` stays the single source of truth for local MySQL
// development. PostgreSQL migrations for Neon need their own schema file
// (Prisma migration history is provider-specific and lives next to the schema
// it was generated from), so this script copies the schema and only changes
// the datasource block. Never edit the generated file by hand.
import { mkdir, readFile, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const apiRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const sourcePath = path.join(apiRoot, "prisma", "schema.prisma");
const targetDir = path.join(apiRoot, "prisma", "postgres");
const targetPath = path.join(targetDir, "schema.prisma");

const source = await readFile(sourcePath, "utf8");

if (!source.includes('provider = "mysql"')) {
  throw new Error(`Expected a MySQL datasource in ${sourcePath}`);
}

const datasource = `datasource db {
  provider  = "postgresql"
  url       = env("DATABASE_URL")
  // Neon: migrations use the direct connection; the API uses the pooled URL.
  directUrl = env("DIRECT_URL")
}`;

const generated = source
  .replace(/datasource db \{[\s\S]*?\}/, datasource)
  .replace(
    "// TechDaily database schema.",
    "// GENERATED FILE - do not edit. PostgreSQL variant of prisma/schema.prisma.\n// Regenerate with: npm run prisma:generate:postgres (or prisma:migrate:postgres).",
  );

await mkdir(targetDir, { recursive: true });
await writeFile(targetPath, generated, "utf8");
console.log(`Wrote ${path.relative(apiRoot, targetPath)}`);
