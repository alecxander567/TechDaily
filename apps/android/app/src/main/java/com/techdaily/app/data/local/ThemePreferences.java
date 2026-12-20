package com.techdaily.app.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Stores the appearance choice on the device. Theme is a per-device setting,
 * not account data, so it is intentionally not synced to the backend.
 */
public final class ThemePreferences {

    private static final String PREFS_NAME = "appearance";
    private static final String KEY_DARK_MODE = "dark_mode";

    private ThemePreferences() {
    }

    public static boolean isDarkMode(@NonNull Context context) {
        return settings(context).getBoolean(KEY_DARK_MODE, false);
    }

    /**
     * Saves and applies the choice. Changing the night mode recreates the
     * current activity, and Navigation restores the current destination.
     */
    public static void setDarkMode(@NonNull Context context, boolean enabled) {
        settings(context).edit().putBoolean(KEY_DARK_MODE, enabled).apply();
        apply(enabled);
    }

    /** Applies the saved choice; called before any activity is created. */
    public static void applySaved(@NonNull Context context) {
        apply(isDarkMode(context));
    }

    /** Maps the stored flag to an AppCompat night mode. Package-visible for tests. */
    static int nightModeFor(boolean darkMode) {
        return darkMode ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
    }

    private static void apply(boolean darkMode) {
        AppCompatDelegate.setDefaultNightMode(nightModeFor(darkMode));
    }

    private static SharedPreferences settings(@NonNull Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
