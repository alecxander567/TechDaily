package com.techdaily.app;

import android.app.Application;

import com.techdaily.app.di.AppContainer;

public class TechDailyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppContainer.init(this);
    }
}
