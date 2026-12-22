import { PrismaClient } from "@prisma/client";
import { INSIGHT_CATEGORIES } from "../src/modules/insights/insight-categories";

const prisma = new PrismaClient();

// Reference data only. Daily challenges and insights are generated on demand
// by the content services, so there is nothing to seed for them.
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

// The supported insight categories live in one place; the seed only mirrors
// them into the database for local browsing.
const categories = Object.entries(INSIGHT_CATEGORIES).map(([slug, category]) => ({
  slug,
  name: category.name,
  description: category.description,
}));

async function main(): Promise<void> {
  for (const language of languages) {
    await prisma.programmingLanguage.upsert({
      where: { slug: language.slug },
      update: { name: language.name, isActive: true },
      create: language,
    });
  }
  console.log(`Seeded ${languages.length} programming languages.`);

  for (const category of categories) {
    await prisma.techCategory.upsert({
      where: { slug: category.slug },
      update: { name: category.name, description: category.description },
      create: category,
    });
  }
  console.log(`Seeded ${categories.length} tech categories.`);
}

main()
  .catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
  })
  .finally(() => void prisma.$disconnect());
