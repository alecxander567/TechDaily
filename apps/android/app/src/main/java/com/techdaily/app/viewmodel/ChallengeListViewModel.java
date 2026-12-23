package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;

import java.util.List;

/** Presentation state for the challenge browser and today's challenge card. */
public class ChallengeListViewModel extends ViewModel {

    private static final int PAGE_SIZE = 20;

    private final ChallengeRepository challengeRepository =
            AppContainer.get().challengeRepository();
    private final DailyContentRepository dailyContentRepository =
            AppContainer.get().dailyContentRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> generating = new MutableLiveData<>(false);
    private final MutableLiveData<Challenge> todayChallenge = new MutableLiveData<>(null);
    private final MutableLiveData<List<Challenge>> challenges = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<Boolean> getGenerating() {
        return generating;
    }

    @NonNull
    public LiveData<Challenge> getTodayChallenge() {
        return todayChallenge;
    }

    @NonNull
    public LiveData<List<Challenge>> getChallenges() {
        return challenges;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        dailyContentRepository.getToday(result -> {
            if (result.isSuccess()) {
                todayChallenge.setValue(
                        result.getData() != null ? result.getData().getChallenge() : null);
            } else {
                error.setValue(result.getError());
            }
            loadChallenges();
        });
    }

    private void loadChallenges() {
        challengeRepository.getChallenges(1, PAGE_SIZE, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                challenges.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    /** Asks the server to generate today's challenge, then refreshes the screen. */
    public void generateToday() {
        if (Boolean.TRUE.equals(generating.getValue())) {
            return;
        }
        generating.setValue(true);
        error.setValue(null);
        challengeRepository.generateTodayChallenge(result -> {
            generating.setValue(false);
            if (result.isSuccess()) {
                todayChallenge.setValue(result.getData());
                loadChallenges();
            } else {
                error.setValue(result.getError());
            }
        });
    }

    @Nullable
    public String getErrorValue() {
        return error.getValue();
    }
}
