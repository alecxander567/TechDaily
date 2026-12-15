import { PrismaClient } from "@prisma/client";
import { calendarDateToUtc, dateInTimeZone } from "../src/shared/utils/date";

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

interface SeedChallenge {
  title: string;
  description: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  category: string;
  requirements: string;
  examples: string;
  referenceSolution: string;
  hints: string[];
  versions: { slug: string; starterCode: string; referenceSolution: string }[];
}

const challenges: SeedChallenge[] = [
  {
    title: "Reverse a String",
    description: "Write a function that returns a string with its characters in reverse order.",
    difficulty: "EASY",
    category: "Strings",
    requirements:
      "- Accept a single string.\n- Return a new string in reverse order.\n- Handle empty strings and spaces without errors.",
    examples: 'reverse("hello") -> "olleh"\nreverse("TechDaily") -> "ylaiDhceT"\nreverse("") -> ""',
    referenceSolution:
      "Iterate from the end of the string to the start and append each character to the result.",
    hints: [
      "You can read the string from the last index down to index 0.",
      "Building a new string avoids mutating the input.",
    ],
    versions: [
      {
        slug: "java",
        starterCode:
          "public class Solution {\n    public static String reverse(String input) {\n        // TODO: implement\n        return input;\n    }\n}",
        referenceSolution:
          "public class Solution {\n    public static String reverse(String input) {\n        StringBuilder result = new StringBuilder();\n        for (int i = input.length() - 1; i >= 0; i--) {\n            result.append(input.charAt(i));\n        }\n        return result.toString();\n    }\n}",
      },
      {
        slug: "python",
        starterCode: "def reverse(text: str) -> str:\n    # TODO: implement\n    return text",
        referenceSolution: "def reverse(text: str) -> str:\n    return text[::-1]",
      },
      {
        slug: "javascript",
        starterCode: "function reverse(text) {\n  // TODO: implement\n  return text;\n}",
        referenceSolution:
          "function reverse(text) {\n  return text.split('').reverse().join('');\n}",
      },
    ],
  },
  {
    title: "Two Sum",
    description:
      "Given an array of integers and a target value, return the indexes of two numbers that add up to the target.",
    difficulty: "MEDIUM",
    category: "Arrays",
    requirements:
      "- Return the indexes of exactly two numbers.\n- Each input has at most one valid answer.\n- Do not use the same element twice.",
    examples: "twoSum([2, 7, 11, 15], 9) -> [0, 1]\ntwoSum([3, 2, 4], 6) -> [1, 2]",
    referenceSolution:
      "Store each value's index in a map while scanning. For each number, check whether target - number was already seen.",
    hints: [
      "A nested loop works but is O(n^2).",
      "A hash map lets you remember values you have already visited.",
    ],
    versions: [
      {
        slug: "java",
        starterCode:
          "import java.util.*;\n\npublic class Solution {\n    public static int[] twoSum(int[] numbers, int target) {\n        // TODO: implement\n        return new int[] { -1, -1 };\n    }\n}",
        referenceSolution:
          "import java.util.*;\n\npublic class Solution {\n    public static int[] twoSum(int[] numbers, int target) {\n        Map<Integer, Integer> seen = new HashMap<>();\n        for (int i = 0; i < numbers.length; i++) {\n            int complement = target - numbers[i];\n            if (seen.containsKey(complement)) {\n                return new int[] { seen.get(complement), i };\n            }\n            seen.put(numbers[i], i);\n        }\n        return new int[] { -1, -1 };\n    }\n}",
      },
      {
        slug: "python",
        starterCode:
          "def two_sum(numbers: list[int], target: int) -> list[int]:\n    # TODO: implement\n    return [-1, -1]",
        referenceSolution:
          "def two_sum(numbers: list[int], target: int) -> list[int]:\n    seen = {}\n    for index, value in enumerate(numbers):\n        complement = target - value\n        if complement in seen:\n            return [seen[complement], index]\n        seen[value] = index\n    return [-1, -1]",
      },
    ],
  },
  {
    title: "Balanced Parentheses",
    description:
      "Determine whether a string made of brackets is balanced: every opening bracket has a matching closing bracket in the correct order.",
    difficulty: "MEDIUM",
    category: "Stacks",
    requirements:
      "- Consider the characters (), [], and {}.\n- Return true when the string is balanced and false otherwise.\n- Ignore other characters.",
    examples: 'isBalanced("([]{})") -> true\nisBalanced("([)]") -> false\nisBalanced("") -> true',
    referenceSolution:
      "Push opening brackets onto a stack. For a closing bracket, the stack top must be its matching opener.",
    hints: [
      "Think about the most recently opened bracket.",
      "A stack is the natural data structure for last-in, first-out matching.",
    ],
    versions: [
      {
        slug: "java",
        starterCode:
          "import java.util.*;\n\npublic class Solution {\n    public static boolean isBalanced(String input) {\n        // TODO: implement\n        return false;\n    }\n}",
        referenceSolution:
          "import java.util.*;\n\npublic class Solution {\n    public static boolean isBalanced(String input) {\n        Deque<Character> stack = new ArrayDeque<>();\n        Map<Character, Character> pairs = Map.of(')', '(', ']', '[', '}', '{');\n        for (char c : input.toCharArray()) {\n            if (c == '(' || c == '[' || c == '{') {\n                stack.push(c);\n            } else if (pairs.containsKey(c)) {\n                if (stack.isEmpty() || stack.pop() != pairs.get(c)) {\n                    return false;\n                }\n            }\n        }\n        return stack.isEmpty();\n    }\n}",
      },
      {
        slug: "python",
        starterCode: "def is_balanced(text: str) -> bool:\n    # TODO: implement\n    return False",
        referenceSolution:
          "def is_balanced(text: str) -> bool:\n    pairs = {')': '(', ']': '[', '}': '{'}\n    stack = []\n    for char in text:\n        if char in '([{':\n            stack.append(char)\n        elif char in pairs:\n            if not stack or stack.pop() != pairs[char]:\n                return False\n    return not stack",
      },
    ],
  },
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

  const languageRows = await prisma.programmingLanguage.findMany();
  const languageIdBySlug = new Map(languageRows.map((row) => [row.slug, row.id]));

  for (const seed of challenges) {
    const existing = await prisma.codingChallenge.findFirst({ where: { title: seed.title } });
    if (existing) {
      continue;
    }

    await prisma.codingChallenge.create({
      data: {
        title: seed.title,
        description: seed.description,
        difficulty: seed.difficulty,
        category: seed.category,
        requirements: seed.requirements,
        examples: seed.examples,
        referenceSolution: seed.referenceSolution,
        status: "PUBLISHED",
        publishedAt: new Date(),
        hints: {
          create: seed.hints.map((content, index) => ({
            content,
            sortOrder: index + 1,
          })),
        },
        languageVersions: {
          create: seed.versions
            .map((version) => {
              const languageId = languageIdBySlug.get(version.slug);
              return languageId
                ? {
                    languageId,
                    starterCode: version.starterCode,
                    referenceSolution: version.referenceSolution,
                  }
                : null;
            })
            .filter((value): value is NonNullable<typeof value> => value !== null),
        },
      },
    });
  }
  console.log(`Seeded ${challenges.length} coding challenges.`);

  const timezone = process.env.CONTENT_TIMEZONE ?? "Asia/Manila";
  const today = calendarDateToUtc(dateInTimeZone(timezone));
  const todaysChallenge = await prisma.codingChallenge.findFirst({
    where: { status: "PUBLISHED" },
    orderBy: { publishedAt: "desc" },
  });

  if (todaysChallenge) {
    await prisma.dailyContent.upsert({
      where: { contentDate: today },
      update: {
        challengeId: todaysChallenge.id,
        status: "PUBLISHED",
        publishedAt: new Date(),
        timezonePolicy: timezone,
      },
      create: {
        contentDate: today,
        challengeId: todaysChallenge.id,
        status: "PUBLISHED",
        publishedAt: new Date(),
        timezonePolicy: timezone,
      },
    });
    console.log(`Seeded published daily content for ${dateInTimeZone(timezone)}.`);
  }
}

main()
  .catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
  })
  .finally(() => void prisma.$disconnect());
