package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A user's saved manual solution for a challenge and language. */
public final class ChallengeAttempt {

    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";

    private final String id;
    private final String challengeId;
    private final String challengeTitle;
    private final String difficulty;
    private final ProgrammingLanguage language;
    private final String solutionText;
    private final String status;
    @Nullable
    private final String completedAt;
    @Nullable
    private final String updatedAt;

    public ChallengeAttempt(@NonNull String id, @NonNull String challengeId,
                            @NonNull String challengeTitle, @NonNull String difficulty,
                            @NonNull ProgrammingLanguage language, @NonNull String solutionText,
                            @NonNull String status, @Nullable String completedAt,
                            @Nullable String updatedAt) {
        this.id = id;
        this.challengeId = challengeId;
        this.challengeTitle = challengeTitle;
        this.difficulty = difficulty;
        this.language = language;
        this.solutionText = solutionText;
        this.status = status;
        this.completedAt = completedAt;
        this.updatedAt = updatedAt;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getChallengeId() {
        return challengeId;
    }

    @NonNull
    public String getChallengeTitle() {
        return challengeTitle;
    }

    @NonNull
    public String getDifficulty() {
        return difficulty;
    }

    @NonNull
    public ProgrammingLanguage getLanguage() {
        return language;
    }

    @NonNull
    public String getSolutionText() {
        return solutionText;
    }

    @NonNull
    public String getStatus() {
        return status;
    }

    public boolean isCompleted() {
        return STATUS_COMPLETED.equals(status);
    }

    @Nullable
    public String getCompletedAt() {
        return completedAt;
    }

    @Nullable
    public String getUpdatedAt() {
        return updatedAt;
    }
}
