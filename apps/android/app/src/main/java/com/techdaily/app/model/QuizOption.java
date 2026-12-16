package com.techdaily.app.model;

import androidx.annotation.NonNull;

/** One answer choice. {@code isCorrect} is only sent after submission. */
public final class QuizOption {

    private final String id;
    private final String optionText;
    private final int sortOrder;
    private final boolean correct;

    public QuizOption(@NonNull String id, @NonNull String optionText, int sortOrder,
                      boolean correct) {
        this.id = id;
        this.optionText = optionText;
        this.sortOrder = sortOrder;
        this.correct = correct;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getOptionText() {
        return optionText;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isCorrect() {
        return correct;
    }
}
