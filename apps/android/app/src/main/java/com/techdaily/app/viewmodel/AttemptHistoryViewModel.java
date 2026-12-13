package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.ChallengeAttempt;

import java.util.List;

/** Presentation state for the saved attempt history. */
public class AttemptHistoryViewModel extends ViewModel {

    private static final int PAGE_SIZE = 30;

    private final ChallengeRepository challengeRepository =
            AppContainer.get().challengeRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<ChallengeAttempt>> attempts = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<List<ChallengeAttempt>> getAttempts() {
        return attempts;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        challengeRepository.getAttemptHistory(1, PAGE_SIZE, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                attempts.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
