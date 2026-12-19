package com.techdaily.app.reminders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.zone.ZoneRulesException;

public class ReminderTimeTest {

    @Test
    public void returnsSameDayWhenTimeIsAhead() {
        // 05:00 in Asia/Manila (UTC+8), reminder at 06:00.
        Instant from = Instant.parse("2026-12-18T21:00:00Z");
        assertEquals(Instant.parse("2026-12-18T22:00:00Z"),
                ReminderTime.nextOccurrence("Asia/Manila", "06:00", from));
    }

    @Test
    public void rollsToNextDayWhenTimeAlreadyPassed() {
        // 08:00 in Asia/Manila, reminder at 06:00.
        Instant from = Instant.parse("2026-12-19T00:00:00Z");
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"),
                ReminderTime.nextOccurrence("Asia/Manila", "06:00", from));
    }

    @Test
    public void isStrictlyAfterTheCurrentInstant() {
        // Exactly 06:00 in Asia/Manila.
        Instant from = Instant.parse("2026-12-18T22:00:00Z");
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"),
                ReminderTime.nextOccurrence("Asia/Manila", "06:00", from));
    }

    @Test
    public void usesPostTransitionOffsetOnSpringForwardDay() {
        // 2026-03-08: New York moves from EST (-5) to EDT (-4) at 02:00.
        Instant from = Instant.parse("2026-03-08T05:00:00Z"); // 00:00 EST
        assertEquals(Instant.parse("2026-03-08T10:00:00Z"), // 06:00 EDT
                ReminderTime.nextOccurrence("America/New_York", "06:00", from));
    }

    @Test
    public void rejectsInvalidTimeZoneAndClock() {
        Instant from = Instant.parse("2026-12-18T21:00:00Z");
        assertThrows(ZoneRulesException.class,
                () -> ReminderTime.nextOccurrence("Mars/Olympus", "06:00", from));
        assertThrows(DateTimeParseException.class,
                () -> ReminderTime.nextOccurrence("UTC", "6:00", from));
    }
}
