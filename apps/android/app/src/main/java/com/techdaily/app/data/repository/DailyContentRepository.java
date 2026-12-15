package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.DailyContent;

/** Retrieves the content set published for the current date. */
public final class DailyContentRepository {

    private final ApiService api;

    public DailyContentRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getToday(@NonNull RepositoryCallback<DailyContent> callback) {
        RemoteCalls.enqueue(api.getTodayContent(), callback,
                body -> Mappers.toDailyContent(body.dailyContent));
    }
}
