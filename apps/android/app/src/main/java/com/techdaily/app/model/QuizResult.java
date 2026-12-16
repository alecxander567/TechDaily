package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** A submitted quiz attempt with score and per-question explanations. */
public final class QuizResult {

    private final String id;
    private final String insightId;
    private final int score;
    private final int totalQuestions;
    @Nullable
    private final String submittedAt;
    private final List<QuizQuestionResult> questions;

    public QuizResult(@NonNull String id, @NonNull String insightId, int score,
                      int totalQuestions, @Nullable String submittedAt,
                      @NonNull List<QuizQuestionResult> questions) {
        this.id = id;
        this.insightId = insightId;
        this.score = score;
        this.totalQuestions = totalQuestions;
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
    public String getSubmittedAt() {
        return submittedAt;
    }

    @NonNull
    public List<QuizQuestionResult> getQuestions() {
        return questions;
    }
}
