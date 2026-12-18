package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.data.repository.NewsRepository;
import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.DailyContent;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.Streak;

import java.util.List;

/** Presentation state for the home screen's daily content and tech news. */
public class HomeViewModel extends ViewModel {

    private final DailyContentRepository dailyContentRepository =
            AppContainer.get().dailyContentRepository();
    private final NewsRepository newsRepository = AppContainer.get().newsRepository();
    private final ProgressRepository progressRepository = AppContainer.get().progressRepository();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Challenge> todayChallenge = new MutableLiveData<>(null);
    private final MutableLiveData<Insight> todayInsight = new MutableLiveData<>(null);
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

    @NonNull
    public LiveData<Insight> getTodayInsight() {
        return todayInsight;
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
                todayChallenge.setValue(content != null ? content.getChallenge() : null);
                todayInsight.setValue(content != null ? content.getInsight() : null);
            } else {
                error.setValue(result.getError());
            }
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
