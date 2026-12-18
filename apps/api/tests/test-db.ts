import { prisma } from "../src/database/prisma";

/** Integration tests run only when a dedicated test database is configured. */
export const hasTestDatabase = Boolean(process.env.TEST_DATABASE_URL);

export async function resetDatabase(): Promise<void> {
  if (!hasTestDatabase) {
    return;
  }

  await prisma.contentGenerationRun.deleteMany();
  await prisma.dailyActivity.deleteMany();
  await prisma.dailyContent.deleteMany();
  await prisma.bookmark.deleteMany();
  await prisma.techNewsItem.deleteMany();
  await prisma.quizResponse.deleteMany();
  await prisma.quizAttempt.deleteMany();
  await prisma.quizQuestion.deleteMany();
  await prisma.userChallengeAttempt.deleteMany();
  await prisma.challengeLanguageVersion.deleteMany();
  await prisma.challengeHint.deleteMany();
  await prisma.codingChallenge.deleteMany();
  await prisma.techInsight.deleteMany();
  await prisma.techCategory.deleteMany();
  await prisma.refreshToken.deleteMany();
  await prisma.userPreference.deleteMany();
  await prisma.user.deleteMany();
  await prisma.programmingLanguage.deleteMany();
}
