package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A saved insight bookmark owned by the current user. */
public final class Bookmark {

    public static final String TARGET_INSIGHT = "INSIGHT";

    private final String id;
    private final String targetType;
    private final String targetId;
    @Nullable
    private final String createdAt;
    private final Insight insight;

    public Bookmark(@NonNull String id, @NonNull String targetType, @NonNull String targetId,
                    @Nullable String createdAt, @NonNull Insight insight) {
        this.id = id;
        this.targetType = targetType;
        this.targetId = targetId;
        this.createdAt = createdAt;
        this.insight = insight;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getTargetType() {
        return targetType;
    }

    @NonNull
    public String getTargetId() {
        return targetId;
    }

    @Nullable
    public String getCreatedAt() {
        return createdAt;
    }

    @NonNull
    public Insight getInsight() {
        return insight;
    }
}
