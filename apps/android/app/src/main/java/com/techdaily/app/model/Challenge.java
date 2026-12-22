package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;

/** A coding challenge with the fields available from the list or detail API. */
public final class Challenge {

    private final String id;
    private final String title;
    private final String description;
    private final String difficulty;
    private final String category;
    @Nullable
    private final String publishedAt;
    @Nullable
    private final String requirements;
    @Nullable
    private final String examples;
    private final int hintsCount;
    private final List<ChallengeLanguageVersion> languageVersions;
    private final boolean completed;

    public Challenge(@NonNull String id, @NonNull String title, @NonNull String description,
                     @NonNull String difficulty, @NonNull String category,
                     @Nullable String publishedAt, @Nullable String requirements,
                     @Nullable String examples, int hintsCount,
                     @Nullable List<ChallengeLanguageVersion> languageVersions,
                     boolean completed) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.category = category;
        this.publishedAt = publishedAt;
        this.requirements = requirements;
        this.examples = examples;
        this.hintsCount = hintsCount;
        this.languageVersions = languageVersions != null
                ? Collections.unmodifiableList(languageVersions)
                : Collections.emptyList();
        this.completed = completed;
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
    public String getDescription() {
        return description;
    }

    @NonNull
    public String getDifficulty() {
        return difficulty;
    }

    @NonNull
    public String getCategory() {
        return category;
    }

    @Nullable
    public String getPublishedAt() {
        return publishedAt;
    }

    @Nullable
    public String getRequirements() {
        return requirements;
    }

    @Nullable
    public String getExamples() {
        return examples;
    }

    public int getHintsCount() {
        return hintsCount;
    }

    @NonNull
    public List<ChallengeLanguageVersion> getLanguageVersions() {
        return languageVersions;
    }

    /** True when the user has a completed attempt for this challenge. */
    public boolean isCompleted() {
        return completed;
    }
}
