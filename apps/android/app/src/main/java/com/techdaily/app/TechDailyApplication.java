package com.techdaily.app;

import android.app.Application;

import com.techdaily.app.data.local.ThemePreferences;
import com.techdaily.app.di.AppContainer;

public class TechDailyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Apply the saved theme before any activity is created.
        ThemePreferences.applySaved(this);
        AppContainer.init(this);
    }
}
