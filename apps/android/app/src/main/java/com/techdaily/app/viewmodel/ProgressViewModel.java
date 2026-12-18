package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.ActivityEntry;
import com.techdaily.app.model.ProgressOverview;

import java.util.List;

/** Presentation state for the progress overview and its recent activity. */
public class ProgressViewModel extends ViewModel {

    private static final int RECENT_LIMIT = 5;

    private final ProgressRepository progressRepository = AppContainer.get().progressRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<ProgressOverview> overview = new MutableLiveData<>(null);
    private final MutableLiveData<List<ActivityEntry>> recentActivity = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<ProgressOverview> getOverview() {
        return overview;
    }

    @NonNull
    public LiveData<List<ActivityEntry>> getRecentActivity() {
        return recentActivity;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        progressRepository.getOverview(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                overview.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
        progressRepository.getHistory(1, RECENT_LIMIT, result -> {
            if (result.isSuccess()) {
                recentActivity.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
