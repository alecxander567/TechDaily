package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.Bookmark;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.InsightCategory;

import java.util.List;

/** Insight delivery, category browsing, and insight bookmarks. */
public final class InsightRepository {

    private static final int PAGE_SIZE = 20;

    private final ApiService api;

    public InsightRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getInsights(@Nullable String categorySlug,
                            @NonNull RepositoryCallback<List<Insight>> callback) {
        RemoteCalls.enqueue(api.getInsights(1, PAGE_SIZE, categorySlug), callback,
                body -> Mappers.toInsights(body.items));
    }

    public void getCategories(@NonNull RepositoryCallback<List<InsightCategory>> callback) {
        RemoteCalls.enqueue(api.getInsightCategories(), callback,
                body -> Mappers.toCategories(body.categories));
    }

    public void getInsight(@NonNull String insightId,
                           @NonNull RepositoryCallback<Insight> callback) {
        RemoteCalls.enqueue(api.getInsight(insightId), callback,
                body -> Mappers.toInsight(body.insight));
    }

    public void generateTodayInsight(@NonNull RepositoryCallback<Insight> callback) {
        RemoteCalls.enqueue(api.generateTodayInsight(), callback,
                body -> Mappers.toInsight(body.insight));
    }

    public void getBookmarks(@NonNull RepositoryCallback<List<Bookmark>> callback) {
        RemoteCalls.enqueue(api.getBookmarks(1, PAGE_SIZE), callback,
                body -> Mappers.toBookmarks(body.items));
    }

    public void addBookmark(@NonNull String insightId,
                            @NonNull RepositoryCallback<Bookmark> callback) {
        ApiDtos.CreateBookmarkRequest request = new ApiDtos.CreateBookmarkRequest();
        request.targetType = Bookmark.TARGET_INSIGHT;
        request.targetId = insightId;
        RemoteCalls.enqueue(api.addBookmark(request), callback,
                body -> Mappers.toBookmark(body.bookmark));
    }

    public void removeBookmark(@NonNull String bookmarkId,
                               @NonNull RepositoryCallback<Boolean> callback) {
        RemoteCalls.enqueueAction(api.removeBookmark(bookmarkId), callback);
    }
}
