package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.NewsRepository;
import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.Streak;

import java.util.List;

/** Presentation state for the home screen's tech news and learning streak. */
public class HomeViewModel extends ViewModel {

    private final NewsRepository newsRepository = AppContainer.get().newsRepository();
    private final ProgressRepository progressRepository = AppContainer.get().progressRepository();

    private final MutableLiveData<Streak> streak = new MutableLiveData<>(null);
    private final MutableLiveData<String> streakError = new MutableLiveData<>(null);

    private final MutableLiveData<Boolean> newsLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> newsError = new MutableLiveData<>(null);
    private final MutableLiveData<List<NewsItem>> news = new MutableLiveData<>(null);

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
        loadNews();
        loadStreak();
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
