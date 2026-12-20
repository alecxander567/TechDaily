package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A technology insight. List responses only fill the summary fields; detail
 * responses add the lesson body sections and the current user's bookmark id.
 */
public final class Insight {

    private final String id;
    private final String title;
    private final InsightCategory category;
    private final String introduction;
    @Nullable
    private final String body;
    @Nullable
    private final String practicalExample;
    @Nullable
    private final String realWorldApplication;
    @Nullable
    private final String keyTakeaway;
    private final int estimatedReadMinutes;
    @Nullable
    private final String publishedAt;
    @Nullable
    private final String bookmarkId;
    @Nullable
    private final String sourceUrl;
    private final boolean quizCompleted;

    public Insight(@NonNull String id, @NonNull String title, @NonNull InsightCategory category,
                   @NonNull String introduction, @Nullable String body,
                   @Nullable String practicalExample, @Nullable String realWorldApplication,
                   @Nullable String keyTakeaway, int estimatedReadMinutes,
                   @Nullable String publishedAt, @Nullable String bookmarkId,
                   @Nullable String sourceUrl, boolean quizCompleted) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.introduction = introduction;
        this.body = body;
        this.practicalExample = practicalExample;
        this.realWorldApplication = realWorldApplication;
        this.keyTakeaway = keyTakeaway;
        this.estimatedReadMinutes = estimatedReadMinutes;
        this.publishedAt = publishedAt;
        this.bookmarkId = bookmarkId;
        this.sourceUrl = sourceUrl;
        this.quizCompleted = quizCompleted;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getTitle() {
        return title;
    }

    @NonNull
    public InsightCategory getCategory() {
        return category;
    }

    @NonNull
    public String getIntroduction() {
        return introduction;
    }

    @Nullable
    public String getBody() {
        return body;
    }

    @Nullable
    public String getPracticalExample() {
        return practicalExample;
    }

    @Nullable
    public String getRealWorldApplication() {
        return realWorldApplication;
    }

    @Nullable
    public String getKeyTakeaway() {
        return keyTakeaway;
    }

    public int getEstimatedReadMinutes() {
        return estimatedReadMinutes;
    }

    @Nullable
    public String getPublishedAt() {
        return publishedAt;
    }

    @Nullable
    public String getBookmarkId() {
        return bookmarkId;
    }

    @Nullable
    public String getSourceUrl() {
        return sourceUrl;
    }

    public boolean isBookmarked() {
        return bookmarkId != null && !bookmarkId.isEmpty();
    }

    /** True once the user has submitted the quiz for this insight. */
    public boolean isQuizCompleted() {
        return quizCompleted;
    }
}
