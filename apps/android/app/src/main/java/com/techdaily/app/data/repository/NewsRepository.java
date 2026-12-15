package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.NewsItem;

import java.util.List;

/** Daily tech news snapshot delivered by the TechDaily API. */
public final class NewsRepository {

    private final ApiService api;

    public NewsRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getTodayNews(@NonNull RepositoryCallback<List<NewsItem>> callback) {
        RemoteCalls.enqueue(api.getTodayNews(), callback,
                body -> Mappers.toNewsItems(body.news != null ? body.news.items : null));
    }
}
