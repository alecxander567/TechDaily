package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.ActivityEntry;

import java.util.List;

/** Presentation state for the full activity history. */
public class ActivityHistoryViewModel extends ViewModel {

    private static final int PAGE_SIZE = 30;

    private final ProgressRepository progressRepository = AppContainer.get().progressRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<ActivityEntry>> activities = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<List<ActivityEntry>> getActivities() {
        return activities;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        progressRepository.getHistory(1, PAGE_SIZE, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                activities.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
