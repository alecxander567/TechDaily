package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** A graded question with the answer key and explanation, post-submission. */
public final class QuizQuestionResult {

    private final String questionId;
    private final String questionText;
    private final String explanation;
    @Nullable
    private final String selectedOptionId;
    @Nullable
    private final String correctOptionId;
    private final boolean correct;
    private final List<QuizOption> options;

    public QuizQuestionResult(@NonNull String questionId, @NonNull String questionText,
                              @NonNull String explanation, @Nullable String selectedOptionId,
                              @Nullable String correctOptionId, boolean correct,
                              @NonNull List<QuizOption> options) {
        this.questionId = questionId;
        this.questionText = questionText;
        this.explanation = explanation;
        this.selectedOptionId = selectedOptionId;
        this.correctOptionId = correctOptionId;
        this.correct = correct;
        this.options = options;
    }

    @NonNull
    public String getQuestionId() {
        return questionId;
    }

    @NonNull
    public String getQuestionText() {
        return questionText;
    }

    @NonNull
    public String getExplanation() {
        return explanation;
    }

    @Nullable
    public String getSelectedOptionId() {
        return selectedOptionId;
    }

    @Nullable
    public String getCorrectOptionId() {
        return correctOptionId;
    }

    public boolean isCorrect() {
        return correct;
    }

    @NonNull
    public List<QuizOption> getOptions() {
        return options;
    }

    @NonNull
    public String getSelectedOptionText() {
        return optionText(selectedOptionId);
    }

    @NonNull
    public String getCorrectOptionText() {
        return optionText(correctOptionId);
    }

    @NonNull
    private String optionText(@Nullable String optionId) {
        if (optionId != null) {
            for (QuizOption option : options) {
                if (optionId.equals(option.getId())) {
                    return option.getOptionText();
                }
            }
        }
        return "";
    }
}
