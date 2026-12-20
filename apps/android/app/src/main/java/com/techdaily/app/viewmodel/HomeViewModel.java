package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.data.repository.NewsRepository;
import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.DailyContent;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.Streak;

import java.util.List;

/** Presentation state for the home screen's daily content and tech news. */
public class HomeViewModel extends ViewModel {

    private final DailyContentRepository dailyContentRepository =
            AppContainer.get().dailyContentRepository();
    private final ChallengeRepository challengeRepository = AppContainer.get().challengeRepository();
    private final NewsRepository newsRepository = AppContainer.get().newsRepository();
    private final ProgressRepository progressRepository = AppContainer.get().progressRepository();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Challenge> todayChallenge = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> todayChallengeDone = new MutableLiveData<>(false);
    private final MutableLiveData<Insight> todayInsight = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> todayInsightDone = new MutableLiveData<>(false);
    private final MutableLiveData<Streak> streak = new MutableLiveData<>(null);
    private final MutableLiveData<String> streakError = new MutableLiveData<>(null);

    private final MutableLiveData<Boolean> newsLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> newsError = new MutableLiveData<>(null);
    private final MutableLiveData<List<NewsItem>> news = new MutableLiveData<>(null);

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

    /** True when the user has a completed attempt for today's challenge. */
    @NonNull
    public LiveData<Boolean> getTodayChallengeDone() {
        return todayChallengeDone;
    }

    @NonNull
    public LiveData<Insight> getTodayInsight() {
        return todayInsight;
    }

    /** True when the user has submitted today's insight quiz. */
    @NonNull
    public LiveData<Boolean> getTodayInsightDone() {
        return todayInsightDone;
    }

    @NonNull
    public LiveData<Streak> getStreak() {
        return streak;
    }

    @NonNull
    public LiveData<String> getStreakError() {
        return streakError;
    }

    @NonNull
    public LiveData<Boolean> getNewsLoading() {
        return newsLoading;
    }

    @NonNull
    public LiveData<String> getNewsError() {
        return newsError;
    }

    @NonNull
    public LiveData<List<NewsItem>> getNews() {
        return news;
    }

    public void load() {
        loadDailyContent();
        loadNews();
        loadStreak();
    }

    private void loadDailyContent() {
        loading.setValue(true);
        error.setValue(null);
        dailyContentRepository.getToday(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                DailyContent content = result.getData();
                Challenge challenge = content != null ? content.getChallenge() : null;
                Insight insight = content != null ? content.getInsight() : null;
                todayChallenge.setValue(challenge);
                todayInsight.setValue(insight);
                todayInsightDone.setValue(insight != null && insight.isQuizCompleted());
                if (challenge != null) {
                    loadChallengeStatus(challenge.getId());
                } else {
                    todayChallengeDone.setValue(false);
                }
            } else {
                error.setValue(result.getError());
            }
        });
    }

    /** Re-fetches today's content so completion badges update after a detail screen. */
    public void refreshDailyContent() {
        loadDailyContent();
    }

    private void loadChallengeStatus(@NonNull String challengeId) {
        challengeRepository.getAttempts(challengeId, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                return;
            }
            boolean done = false;
            for (ChallengeAttempt attempt : result.getData()) {
                if (attempt.isCompleted()) {
                    done = true;
                    break;
                }
            }
            todayChallengeDone.setValue(done);
        });
    }

    private void loadNews() {
        newsLoading.setValue(true);
        newsError.setValue(null);
        newsRepository.getTodayNews(result -> {
            newsLoading.setValue(false);
            if (result.isSuccess()) {
                news.setValue(result.getData());
            } else {
                newsError.setValue(result.getError());
            }
        });
    }

    /** The streak is a small Home decoration, so failures only gray it out. */
    private void loadStreak() {
        streakError.setValue(null);
        progressRepository.getStreak(result -> {
            if (result.isSuccess()) {
                streak.setValue(result.getData());
            } else {
                streak.setValue(null);
                streakError.setValue(result.getError());
            }
        });
    }
}
