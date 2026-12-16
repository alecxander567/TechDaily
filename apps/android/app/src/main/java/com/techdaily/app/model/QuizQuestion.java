package com.techdaily.app.model;

import androidx.annotation.NonNull;

import java.util.List;

/** A quiz question delivered to the client. Answer keys are server-side only. */
public final class QuizQuestion {

    private final String id;
    private final String questionText;
    private final int sortOrder;
    private final List<QuizOption> options;

    public QuizQuestion(@NonNull String id, @NonNull String questionText, int sortOrder,
                        @NonNull List<QuizOption> options) {
        this.id = id;
        this.questionText = questionText;
        this.sortOrder = sortOrder;
        this.options = options;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getQuestionText() {
        return questionText;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    @NonNull
    public List<QuizOption> getOptions() {
        return options;
    }
}
