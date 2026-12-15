package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.InsightRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Bookmark;
import com.techdaily.app.model.Insight;

/** Presentation state for reading one insight and toggling its bookmark. */
public class InsightDetailViewModel extends ViewModel {

    private final InsightRepository insightRepository = AppContainer.get().insightRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Insight> insight = new MutableLiveData<>(null);
    private final MutableLiveData<String> bookmarkId = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<Boolean> getSaving() {
        return saving;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<Insight> getInsight() {
        return insight;
    }

    @NonNull
    public LiveData<String> getBookmarkId() {
        return bookmarkId;
    }

    public void load(@NonNull String insightId) {
        loading.setValue(true);
        error.setValue(null);
        insightRepository.getInsight(insightId, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                Insight loaded = result.getData();
                insight.setValue(loaded);
                bookmarkId.setValue(loaded != null ? loaded.getBookmarkId() : null);
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void toggleBookmark() {
        Insight current = insight.getValue();
        if (current == null || Boolean.TRUE.equals(saving.getValue())) {
            return;
        }

        String existingBookmarkId = bookmarkId.getValue();
        saving.setValue(true);
        error.setValue(null);

        if (existingBookmarkId != null && !existingBookmarkId.isEmpty()) {
            insightRepository.removeBookmark(existingBookmarkId, result -> {
                saving.setValue(false);
                if (result.isSuccess()) {
                    bookmarkId.setValue(null);
                } else {
                    error.setValue(result.getError());
                }
            });
            return;
        }

        insightRepository.addBookmark(current.getId(), result -> {
            saving.setValue(false);
            if (result.isSuccess()) {
                Bookmark bookmark = result.getData();
                bookmarkId.setValue(bookmark != null ? bookmark.getId() : null);
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
