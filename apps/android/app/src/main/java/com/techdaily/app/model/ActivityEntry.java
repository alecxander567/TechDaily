package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** One completed activity shown in the progress history. */
public final class ActivityEntry {

    public static final String TYPE_CHALLENGE = "CHALLENGE_COMPLETED";
    public static final String TYPE_QUIZ = "QUIZ_COMPLETED";

    @NonNull
    private final String id;
    @NonNull
    private final String activityType;
    @Nullable
    private final String activityDate;
    @Nullable
    private final String completedAt;
    @Nullable
    private final String title;
    @Nullable
    private final String detail;

    public ActivityEntry(@NonNull String id, @NonNull String activityType,
                         @Nullable String activityDate, @Nullable String completedAt,
                         @Nullable String title, @Nullable String detail) {
        this.id = id;
        this.activityType = activityType;
        this.activityDate = activityDate;
        this.completedAt = completedAt;
        this.title = title;
        this.detail = detail;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getActivityType() {
        return activityType;
    }

    public boolean isChallenge() {
        return TYPE_CHALLENGE.equals(activityType);
    }

    @Nullable
    public String getActivityDate() {
        return activityDate;
    }

    @Nullable
    public String getCompletedAt() {
        return completedAt;
    }

    @Nullable
    public String getTitle() {
        return title;
    }

    @Nullable
    public String getDetail() {
        return detail;
    }
}
