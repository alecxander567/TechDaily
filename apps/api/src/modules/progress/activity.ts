import type { ActivityType, Prisma } from "@prisma/client";
import { env } from "../../config/env";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";

export interface CompletedActivityInput {
  userId: string;
  activityType: ActivityType;
  referenceId: string;
  activityDate: Date;
  completedAt: Date;
}

/**
 * Resolves "today" as a DATE value in the global content timezone. The same
 * calendar date drives daily content, so a completion near midnight counts
 * toward the same day the user is reading.
 */
export function activityDateForUser(): Date {
  return calendarDateToUtc(dateInTimeZone(env.CONTENT_TIMEZONE));
}

/**
 * Records one completed activity inside an existing transaction. The unique
 * (user, type, reference) constraint makes retries a no-op instead of a
 * duplicate day of activity.
 */
export async function recordCompletedActivity(
  tx: Prisma.TransactionClient,
  input: CompletedActivityInput,
): Promise<void> {
  await tx.dailyActivity.createMany({ data: [input], skipDuplicates: true });
}
