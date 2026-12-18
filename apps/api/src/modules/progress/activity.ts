import type { ActivityType, Prisma } from "@prisma/client";
import { calendarDateToUtc, dateInTimeZone } from "../../shared/utils/date";
import { safeTimeZone } from "../../shared/utils/timezone";
import { preferencesRepository } from "../preferences/preferences.repository";

export interface CompletedActivityInput {
  userId: string;
  activityType: ActivityType;
  referenceId: string;
  activityDate: Date;
  completedAt: Date;
}

/**
 * Resolves "today" for the user as a DATE value. The user's preference
 * timezone decides the calendar date, so a completion just before midnight
 * counts toward the correct day. Falls back to UTC when no preference exists.
 */
export async function activityDateForUser(userId: string): Promise<Date> {
  const preference = await preferencesRepository.findByUserId(userId);
  const timezone = safeTimeZone(preference?.timezone);
  return calendarDateToUtc(dateInTimeZone(timezone));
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
