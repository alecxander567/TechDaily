package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A user's saved manual solution for a challenge and language. */
public final class ChallengeAttempt {

    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String VERDICT_CORRECT = "CORRECT";
    public static final String VERDICT_INCORRECT = "INCORRECT";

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
    @Nullable
    private final String verdict;
    @Nullable
    private final String reviewFeedback;
    @Nullable
    private final String reviewedAt;

    public ChallengeAttempt(@NonNull String id, @NonNull String challengeId,
                            @NonNull String challengeTitle, @NonNull String difficulty,
                            @NonNull ProgrammingLanguage language, @NonNull String solutionText,
                            @NonNull String status, @Nullable String completedAt,
                            @Nullable String updatedAt, @Nullable String verdict,
                            @Nullable String reviewFeedback, @Nullable String reviewedAt) {
        this.id = id;
        this.challengeId = challengeId;
        this.challengeTitle = challengeTitle;
        this.difficulty = difficulty;
        this.language = language;
        this.solutionText = solutionText;
        this.status = status;
        this.completedAt = completedAt;
        this.updatedAt = updatedAt;
        this.verdict = verdict;
        this.reviewFeedback = reviewFeedback;
        this.reviewedAt = reviewedAt;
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

    @Nullable
    public String getVerdict() {
        return verdict;
    }

    @Nullable
    public String getReviewFeedback() {
        return reviewFeedback;
    }

    @Nullable
    public String getReviewedAt() {
        return reviewedAt;
    }

    public boolean hasReview() {
        return verdict != null && !verdict.isEmpty();
    }

    public boolean isCorrect() {
        return VERDICT_CORRECT.equals(verdict);
    }
}
