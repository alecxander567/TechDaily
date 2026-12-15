package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.InsightRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Bookmark;

import java.util.List;

/** Presentation state for the current user's saved insight bookmarks. */
public class BookmarksViewModel extends ViewModel {

    private final InsightRepository insightRepository = AppContainer.get().insightRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<Bookmark>> bookmarks = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<List<Bookmark>> getBookmarks() {
        return bookmarks;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        insightRepository.getBookmarks(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                bookmarks.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void removeBookmark(@NonNull String bookmarkId) {
        error.setValue(null);
        insightRepository.removeBookmark(bookmarkId, result -> {
            if (result.isSuccess()) {
                load();
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
