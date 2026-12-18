/**
 * Supported insight categories. The slug is stored on `tech_categories` and
 * the AI is constrained to these values so browsing and counts stay coherent.
 */
export const INSIGHT_CATEGORIES = {
  "ai-machine-learning": {
    name: "AI & Machine Learning",
    description: "How modern AI systems work and where they help.",
  },
  databases: {
    name: "Databases",
    description: "Data modeling, SQL, and storage systems.",
  },
  "web-development": {
    name: "Web Development",
    description: "How browsers, HTTP, and web APIs fit together.",
  },
  "computer-science": {
    name: "Computer Science",
    description: "Core concepts behind computing.",
  },
  "software-engineering": {
    name: "Software Engineering",
    description: "Practices for building reliable software.",
  },
} as const;

export type InsightCategorySlug = keyof typeof INSIGHT_CATEGORIES;

export const INSIGHT_CATEGORY_SLUGS = Object.keys(INSIGHT_CATEGORIES) as InsightCategorySlug[];
