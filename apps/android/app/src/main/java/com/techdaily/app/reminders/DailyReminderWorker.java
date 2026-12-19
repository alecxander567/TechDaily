package com.techdaily.app.reminders;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/**
 * Shows the daily reminder and chains the next day's work. The chain lives in
 * WorkManager, so reminders keep arriving without the app being opened.
 */
public class DailyReminderWorker extends Worker {

    public DailyReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        ReminderNotifications.showDailyReminder(context);
        ReminderScheduler.scheduleNext(context);
        return Result.success();
    }
}
