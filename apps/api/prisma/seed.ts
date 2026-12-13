import { PrismaClient } from "@prisma/client";

const prisma = new PrismaClient();

const languages = [
  { name: "C#", slug: "csharp" },
  { name: "C++", slug: "cpp" },
  { name: "Go", slug: "go" },
  { name: "Java", slug: "java" },
  { name: "JavaScript", slug: "javascript" },
  { name: "Kotlin", slug: "kotlin" },
  { name: "Python", slug: "python" },
  { name: "Rust", slug: "rust" },
  { name: "SQL", slug: "sql" },
  { name: "TypeScript", slug: "typescript" },
];

async function main(): Promise<void> {
  for (const language of languages) {
    await prisma.programmingLanguage.upsert({
      where: { slug: language.slug },
      update: { name: language.name, isActive: true },
      create: language,
    });
  }
  console.log(`Seeded ${languages.length} programming languages.`);
}

main()
  .catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
  })
  .finally(() => void prisma.$disconnect());
