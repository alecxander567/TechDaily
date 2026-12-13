// Runs before each test file. Points Prisma at the dedicated test database so
// integration tests never touch the development data.
import "dotenv/config";

const testDatabaseUrl = process.env.TEST_DATABASE_URL;
if (testDatabaseUrl) {
  process.env.DATABASE_URL = testDatabaseUrl;
}
