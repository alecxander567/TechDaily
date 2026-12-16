import { describe, expect, it } from "vitest";
import {
  ChallengeGenerationError,
  parseGeneratedChallenge,
} from "../src/modules/challenges/challenge-generation";

function validChallenge() {
  return {
    title: "Group Anagrams",
    description: "Group words that are anagrams of each other.",
    difficulty: "MEDIUM",
    category: "Strings",
    requirements: "- Accept a list of words.\n- Return groups of anagrams.",
    examples: 'group(["eat", "tea", "tan"]) -> [["eat", "tea"], ["tan"]]',
    referenceSolution: "Sort each word's characters and use the sorted key as a map key.",
    hints: [
      "Two words are anagrams when their sorted characters match.",
      "Use a map from the sorted word to its group.",
    ],
    languageVersions: [
      {
        languageSlug: "java",
        starterCode: "class Solution {\n    // TODO: implement\n}",
        referenceSolution: "class Solution {\n    // group by sorted characters\n}",
      },
      {
        languageSlug: "python",
        starterCode: "def group(words):\n    # TODO: implement\n    return []",
        referenceSolution:
          "def group(words):\n    groups = {}\n    for word in words:\n        groups.setdefault(''.join(sorted(word)), []).append(word)\n    return list(groups.values())",
      },
    ],
  };
}

describe("challenge generation parsing", () => {
  it("accepts JSON wrapped in markdown fences", () => {
    const raw = `\`\`\`json\n${JSON.stringify(validChallenge())}\n\`\`\``;
    const challenge = parseGeneratedChallenge(raw);
    expect(challenge.title).toBe("Group Anagrams");
    expect(challenge.languageVersions).toHaveLength(2);
  });

  it("rejects duplicate languages", () => {
    const challenge = validChallenge();
    challenge.languageVersions[1]!.languageSlug = "java";
    expect(() => parseGeneratedChallenge(JSON.stringify(challenge))).toThrow(/Duplicate language/);
  });

  it("rejects reference solutions identical to starter code", () => {
    const challenge = validChallenge();
    challenge.languageVersions[0]!.referenceSolution = challenge.languageVersions[0]!.starterCode;
    expect(() => parseGeneratedChallenge(JSON.stringify(challenge))).toThrow(
      /must differ from the starter code/,
    );
  });

  it("rejects fewer than two hints", () => {
    const challenge = validChallenge();
    challenge.hints = ["Only one hint that is long enough"];
    expect(() => parseGeneratedChallenge(JSON.stringify(challenge))).toThrow(
      ChallengeGenerationError,
    );
  });

  it("rejects an unknown difficulty", () => {
    const raw = JSON.stringify({ ...validChallenge(), difficulty: "EXPERT" });
    expect(() => parseGeneratedChallenge(raw)).toThrow(/failed validation/);
  });

  it("rejects malformed JSON", () => {
    expect(() => parseGeneratedChallenge("{not json}")).toThrow(/not valid JSON/);
  });
});
