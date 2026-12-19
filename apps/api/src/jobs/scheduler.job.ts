import { env } from "../config/env";
import { prisma } from "../database/prisma";
import { dailyContentPublisher } from "../modules/daily-content/daily-content.publisher";
import { calendarDateToUtc, dateInTimeZone } from "../shared/utils/date";
import { nextOccurrence } from "../shared/utils/schedule";

/**
 * Long-running scheduler for hosts without a cron service. It wakes up at
 * CONTENT_PUBLISH_TIME in CONTENT_TIMEZONE, runs the same idempotent publishing
 * as the one-shot job, then schedules the next day.
 */
let timer: NodeJS.Timeout | undefined;
let stopped = false;

function log(payload: Record<string, unknown>): void {
  console.log(JSON.stringify({ event: "daily-content.scheduler", ...payload }));
}

async function runOnce(): Promise<void> {
  const startedAt = Date.now();
  const contentDate = dateInTimeZone(env.CONTENT_TIMEZONE);
  try {
    const result = await dailyContentPublisher.publishForDate(calendarDateToUtc(contentDate));
    log({ ...result, durationMs: Date.now() - startedAt });
  } catch (error) {
    log({
      status: "ERROR",
      contentDate,
      error: error instanceof Error ? error.message : String(error),
      durationMs: Date.now() - startedAt,
    });
  }
}

function scheduleNext(): void {
  if (stopped) {
    return;
  }
  const next = nextOccurrence(env.CONTENT_TIMEZONE, env.CONTENT_PUBLISH_TIME);
  log({
    status: "SCHEDULED",
    nextRunAt: next.toISOString(),
    timezone: env.CONTENT_TIMEZONE,
    publishTime: env.CONTENT_PUBLISH_TIME,
  });
  timer = setTimeout(
    () => {
      void runOnce().finally(scheduleNext);
    },
    Math.max(0, next.getTime() - Date.now()),
  );
}

function shutdown(signal: string): void {
  stopped = true;
  if (timer) {
    clearTimeout(timer);
    timer = undefined;
  }
  log({ status: "STOPPED", signal });
  void prisma.$disconnect().finally(() => process.exit(0));
}

process.on("SIGINT", () => shutdown("SIGINT"));
process.on("SIGTERM", () => shutdown("SIGTERM"));

scheduleNext();
