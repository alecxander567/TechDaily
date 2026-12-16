import { PrismaClient } from "@prisma/client";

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

const categories = [
  {
    name: "Web Development",
    slug: "web-development",
    description: "How browsers, HTTP, and web APIs fit together.",
  },
  {
    name: "Databases",
    slug: "databases",
    description: "Data modeling, SQL, and storage systems.",
  },
  {
    name: "Software Engineering",
    slug: "software-engineering",
    description: "Practices for building reliable software.",
  },
  {
    name: "AI & Machine Learning",
    slug: "ai-machine-learning",
    description: "How modern AI systems work and where they help.",
  },
  {
    name: "Computer Science",
    slug: "computer-science",
    description: "Core concepts behind computing.",
  },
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
