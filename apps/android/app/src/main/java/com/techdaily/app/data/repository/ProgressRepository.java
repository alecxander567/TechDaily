package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.ActivityEntry;
import com.techdaily.app.model.ProgressOverview;
import com.techdaily.app.model.Streak;

import java.util.List;

/** Personal learning progress: overview, streak, and activity history. */
public final class ProgressRepository {

    private final ApiService api;

    public ProgressRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getOverview(@NonNull RepositoryCallback<ProgressOverview> callback) {
        RemoteCalls.enqueue(api.getProgressOverview(), callback,
                body -> Mappers.toProgressOverview(body.overview));
    }

    public void getStreak(@NonNull RepositoryCallback<Streak> callback) {
        RemoteCalls.enqueue(api.getProgressStreak(), callback,
                body -> Mappers.toStreak(body.streak));
    }

    public void getHistory(int page, int limit,
                           @NonNull RepositoryCallback<List<ActivityEntry>> callback) {
        RemoteCalls.enqueue(api.getProgressHistory(page, limit), callback,
                body -> Mappers.toActivityEntries(body.items));
    }
}
