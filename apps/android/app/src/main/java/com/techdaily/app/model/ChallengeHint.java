package com.techdaily.app.model;

import androidx.annotation.NonNull;

/** One progressively revealable hint for a challenge. */
public final class ChallengeHint {

    private final String id;
    private final String content;
    private final int sortOrder;

    public ChallengeHint(@NonNull String id, @NonNull String content, int sortOrder) {
        this.id = id;
        this.content = content;
        this.sortOrder = sortOrder;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getContent() {
        return content;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
