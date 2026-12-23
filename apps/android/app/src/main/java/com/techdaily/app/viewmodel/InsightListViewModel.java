package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.data.repository.InsightRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.InsightCategory;

import java.util.List;
import java.util.Objects;

/** Presentation state for the insight browser, including the category filter. */
public class InsightListViewModel extends ViewModel {

    private final InsightRepository insightRepository = AppContainer.get().insightRepository();
    private final DailyContentRepository dailyContentRepository =
            AppContainer.get().dailyContentRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Insight> todayInsight = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> generating = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<InsightCategory>> categories = new MutableLiveData<>(null);
    private final MutableLiveData<List<Insight>> insights = new MutableLiveData<>(null);

    @Nullable
    private String selectedCategorySlug;

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<Boolean> getGenerating() {
        return generating;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<List<InsightCategory>> getCategories() {
        return categories;
    }

    @NonNull
    public LiveData<List<Insight>> getInsights() {
        return insights;
    }

    @NonNull
    public LiveData<Insight> getTodayInsight() {
        return todayInsight;
    }

    @Nullable
    public String getSelectedCategorySlug() {
        return selectedCategorySlug;
    }

    public void load() {
        error.setValue(null);
        dailyContentRepository.getToday(result -> {
            if (result.isSuccess()) {
                todayInsight.setValue(
                        result.getData() != null ? result.getData().getInsight() : null);
            } else {
                error.setValue(result.getError());
            }
            insightRepository.getCategories(categoryResult -> {
                if (categoryResult.isSuccess()) {
                    categories.setValue(categoryResult.getData());
                } else {
                    error.setValue(categoryResult.getError());
                }
                loadInsights();
            });
        });
    }

    public void selectCategory(@Nullable String slug) {
        if (Objects.equals(selectedCategorySlug, slug)) {
            return;
        }
        selectedCategorySlug = slug;
        loadInsights();
    }

    private void loadInsights() {
        loading.setValue(true);
        error.setValue(null);
        insightRepository.getInsights(selectedCategorySlug, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                insights.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    /** Asks the server to generate today's insight, then refreshes the screen. */
    public void generateToday() {
        if (Boolean.TRUE.equals(generating.getValue())) {
            return;
        }
        generating.setValue(true);
        error.setValue(null);
        insightRepository.generateTodayInsight(result -> {
            generating.setValue(false);
            if (result.isSuccess()) {
                load();
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
