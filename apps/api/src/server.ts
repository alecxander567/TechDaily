import { app } from "./app";
import { env } from "./config/env";
import { prisma } from "./database/prisma";

const server = app.listen(env.PORT, () => {
  console.log(`TechDaily API listening on http://localhost:${env.PORT} (${env.NODE_ENV})`);
});

async function shutdown(signal: NodeJS.Signals): Promise<void> {
  console.log(`Received ${signal}. Shutting down...`);
  server.close(() => {
    void prisma.$disconnect().finally(() => process.exit(0));
  });
}

process.on("SIGINT", (signal) => void shutdown(signal));
process.on("SIGTERM", (signal) => void shutdown(signal));
