package com.techdaily.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FormValidatorTest {

    @Test
    public void loginAcceptsValidCredentials() {
        assertNull(FormValidator.login("user@example.com", "password123"));
    }

    @Test
    public void loginRejectsInvalidInput() {
        assertEquals("Email is required", FormValidator.login("  ", "password123"));
        assertEquals("Enter a valid email address", FormValidator.login("not-an-email", "password123"));
        assertEquals("Password is required", FormValidator.login("user@example.com", ""));
    }

    @Test
    public void registrationRequiresDisplayNameAndLongEnoughPassword() {
        assertEquals("Display name is required",
                FormValidator.registration(" ", "user@example.com", "password123", "password123"));
        assertEquals("Password must be at least 8 characters",
                FormValidator.registration("User", "user@example.com", "short", "short"));
        assertEquals("Passwords do not match",
                FormValidator.registration("User", "user@example.com", "password123", "password124"));
        assertNull(FormValidator.registration(
                "User", "user@example.com", "password123", "password123"));
    }

    @Test
    public void timeValidationUsesTwentyFourHourFormat() {
        assertTrue(FormValidator.isValidTime("00:00"));
        assertTrue(FormValidator.isValidTime("23:59"));
        assertFalse(FormValidator.isValidTime("24:00"));
        assertFalse(FormValidator.isValidTime("7:30"));
        assertFalse(FormValidator.isValidTime("08:60"));
    }

    @Test
    public void preferencesRequireTimezoneAndReminderTimeWhenEnabled() {
        assertEquals("Timezone is required",
                FormValidator.preferences("", false, ""));
        assertEquals("Reminder time is required when reminders are enabled",
                FormValidator.preferences("Asia/Manila", true, ""));
        assertEquals("Reminder time must use HH:MM",
                FormValidator.preferences("Asia/Manila", true, "8:30"));
        assertNull(FormValidator.preferences("Asia/Manila", true, "08:30"));
        assertNull(FormValidator.preferences("Asia/Manila", false, ""));
    }
}
