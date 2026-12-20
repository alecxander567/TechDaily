package com.techdaily.app.data.local;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

public class ThemePreferencesTest {

    @Test
    public void enablesNightModeWhenDarkModeIsOn() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemePreferences.nightModeFor(true));
    }

    @Test
    public void forcesDayModeWhenDarkModeIsOff() {
        // The app was light-only before the toggle, so "off" means light even
        // when the device itself is in dark mode.
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemePreferences.nightModeFor(false));
    }
}
