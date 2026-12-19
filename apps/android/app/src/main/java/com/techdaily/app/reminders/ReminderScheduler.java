package com.techdaily.app.reminders;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.Instant;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/**
 * Schedules the daily reminder with WorkManager.
 *
 * <p>WorkManager persists work across reboots and app restarts, so one chained
 * one-time request is enough: the worker shows the notification and schedules
 * the next day. Settings are cached locally (they are not sensitive) so the
 * chain can re-arm itself without a running UI or network access.
 */
public final class ReminderScheduler {

    private static final String TAG = "ReminderScheduler";
    private static final String WORK_NAME = "daily_learning_reminder";
    private static final String PREFS_NAME = "reminder_settings";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TIME = "time";
    private static final String KEY_TIMEZONE = "timezone";
    private static final String KEY_SIGNATURE = "signature";

    private ReminderScheduler() {
    }

    /**
     * Applies reminder preferences. Called whenever preferences are loaded or
     * saved; unchanged settings leave the already scheduled work untouched so a
     * render right after the reminder time cannot push it to the next day.
     */
    public static void sync(@NonNull Context context, boolean enabled,
                            @Nullable String reminderTime, @NonNull String timeZone) {
        boolean wantsReminder = enabled && reminderTime != null && !reminderTime.trim().isEmpty();
        String signature = wantsReminder + "|" + (reminderTime == null ? "" : reminderTime.trim())
                + "|" + timeZone;

        SharedPreferences preferences = settings(context);
        if (signature.equals(preferences.getString(KEY_SIGNATURE, null))) {
            return;
        }

        preferences.edit()
                .putBoolean(KEY_ENABLED, wantsReminder)
                .putString(KEY_TIME, reminderTime)
                .putString(KEY_TIMEZONE, timeZone)
                .putString(KEY_SIGNATURE, signature)
                .apply();

        if (wantsReminder) {
            scheduleNext(context);
        } else {
            cancel(context);
        }
    }

    /**
     * Enqueues the next reminder from the cached settings. Called by {@link #sync}
     * and by the worker after it shows a notification, chaining the following day.
     */
    public static void scheduleNext(@NonNull Context context) {
        SharedPreferences preferences = settings(context);
        String time = preferences.getString(KEY_TIME, null);
        if (!preferences.getBoolean(KEY_ENABLED, false) || time == null) {
            cancel(context);
            return;
        }

        String timeZone = preferences.getString(KEY_TIMEZONE, TimeZone.getDefault().getID());
        long delayMillis;
        try {
            Instant now = Instant.now();
            delayMillis = Math.max(0L, Duration.between(
                    now, ReminderTime.nextOccurrence(timeZone, time, now)).toMillis());
        } catch (RuntimeException error) {
            // Corrupt cached settings: stop rather than notify at the wrong time.
            Log.w(TAG, "Cannot schedule reminder, clearing cached settings", error);
            preferences.edit().putBoolean(KEY_ENABLED, false).apply();
            cancel(context);
            return;
        }

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DailyReminderWorker.class)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancel(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    /** Cancels reminders and forgets cached settings (used on sign-out). */
    public static void clear(@NonNull Context context) {
        settings(context).edit().clear().apply();
        cancel(context);
    }

    private static SharedPreferences settings(@NonNull Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
