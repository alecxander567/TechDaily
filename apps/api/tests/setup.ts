// Runs before each test file. Points Prisma at the dedicated test database so
// integration tests never touch the development data.
import "dotenv/config";

const testDatabaseUrl = process.env.TEST_DATABASE_URL;
if (testDatabaseUrl) {
  process.env.DATABASE_URL = testDatabaseUrl;
}

// Tests must never call a real AI provider. Individual tests inject fakes;
// leaving the key empty makes the factory fail fast instead of hitting the network.
process.env.OPENROUTER_API_KEY = "";
