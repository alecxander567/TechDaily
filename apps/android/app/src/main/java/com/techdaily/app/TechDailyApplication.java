package com.techdaily.app;

import android.app.Application;

import com.techdaily.app.di.AppContainer;
import com.techdaily.app.reminders.ReminderNotifications;

public class TechDailyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppContainer.init(this);
        ReminderNotifications.createChannel(this);
    }
}
