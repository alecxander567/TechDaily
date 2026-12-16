package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** An in-progress quiz attempt with its questions. */
public final class QuizAttempt {

    private final String id;
    private final String insightId;
    private final int score;
    private final int totalQuestions;
    @Nullable
    private final String startedAt;
    @Nullable
    private final String submittedAt;
    private final List<QuizQuestion> questions;

    public QuizAttempt(@NonNull String id, @NonNull String insightId, int score,
                       int totalQuestions, @Nullable String startedAt,
                       @Nullable String submittedAt, @NonNull List<QuizQuestion> questions) {
        this.id = id;
        this.insightId = insightId;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.startedAt = startedAt;
        this.submittedAt = submittedAt;
        this.questions = questions;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getInsightId() {
        return insightId;
    }

    public int getScore() {
        return score;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    @Nullable
    public String getStartedAt() {
        return startedAt;
    }

    @Nullable
    public String getSubmittedAt() {
        return submittedAt;
    }

    @NonNull
    public List<QuizQuestion> getQuestions() {
        return questions;
    }

    public boolean isSubmitted() {
        return submittedAt != null;
    }
}
