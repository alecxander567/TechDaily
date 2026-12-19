package com.techdaily.app.reminders;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Pure helpers for computing the next daily reminder instant. Kept free of
 * Android APIs so the timezone and DST rules are unit tested on the JVM.
 */
public final class ReminderTime {

    private ReminderTime() {
    }

    /**
     * Next occurrence of a daily HH:MM wall-clock time in an IANA timezone,
     * strictly after {@code from}. A time inside a DST gap resolves forward.
     */
    @NonNull
    public static Instant nextOccurrence(@NonNull String timeZone, @NonNull String clock,
                                         @NonNull Instant from) {
        ZoneId zone = ZoneId.of(timeZone);
        LocalTime target = LocalTime.parse(clock.trim());

        ZonedDateTime candidate = from.atZone(zone)
                .toLocalDate()
                .atTime(target)
                .atZone(zone);
        if (!candidate.toInstant().isAfter(from)) {
            candidate = candidate.plusDays(1);
        }
        return candidate.toInstant();
    }
}
