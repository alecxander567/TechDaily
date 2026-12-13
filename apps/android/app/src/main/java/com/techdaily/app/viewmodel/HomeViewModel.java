package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;

/** Presentation state for the home screen's daily content. */
public class HomeViewModel extends ViewModel {

    private final ChallengeRepository challengeRepository =
            AppContainer.get().challengeRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Challenge> todayChallenge = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<Challenge> getTodayChallenge() {
        return todayChallenge;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        challengeRepository.getTodayContent(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                todayChallenge.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
