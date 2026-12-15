package com.techdaily.app.model;

import androidx.annotation.NonNull;

/** A technology category used to browse insights. */
public final class InsightCategory {

    private final String id;
    private final String name;
    private final String slug;
    private final int insightsCount;

    public InsightCategory(@NonNull String id, @NonNull String name, @NonNull String slug,
                           int insightsCount) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.insightsCount = insightsCount;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getSlug() {
        return slug;
    }

    public int getInsightsCount() {
        return insightsCount;
    }
}
