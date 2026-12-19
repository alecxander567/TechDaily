import { prisma } from "../database/prisma";
import { dailyContentPublisher } from "../modules/daily-content/daily-content.publisher";
import { calendarDateToUtc } from "../shared/utils/date";
import { parseDateArgument, resolveContentDate } from "./daily-content.schedule";

/**
 * One-shot worker entry point. Run it from cron or a platform scheduler (or use
 * scheduler.job.ts). It prepares and publishes the content for one date and is
 * safe to run repeatedly.
 *
 *   npm run job:daily-content
 *   npm run job:daily-content -- --date=2026-12-20
 */
async function run(): Promise<void> {
  const startedAt = Date.now();
  const contentDate = resolveContentDate(parseDateArgument(process.argv.slice(2)));
  const result = await dailyContentPublisher.publishForDate(calendarDateToUtc(contentDate));

  console.log(
    JSON.stringify({
      event: "daily-content.job",
      ...result,
      durationMs: Date.now() - startedAt,
    }),
  );

  if (result.status === "FAILED") {
    process.exitCode = 1;
  }
}

run()
  .catch((error: unknown) => {
    console.error(
      JSON.stringify({
        event: "daily-content.job",
        status: "ERROR",
        error: error instanceof Error ? error.message : String(error),
      }),
    );
    process.exitCode = 1;
  })
  .finally(() => prisma.$disconnect());
