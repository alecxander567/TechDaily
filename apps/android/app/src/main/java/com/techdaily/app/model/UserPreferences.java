package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** User learning preferences. */
public final class UserPreferences {

    private final String experienceLevel;
    private final String preferredLanguageId;
    private final String preferredLanguageName;
    private final String challengeDifficulty;
    private final boolean reminderEnabled;
    private final String reminderTime;
    private final String timezone;

    public UserPreferences(@NonNull String experienceLevel,
                           @Nullable String preferredLanguageId,
                           @Nullable String preferredLanguageName,
                           @NonNull String challengeDifficulty,
                           boolean reminderEnabled,
                           @Nullable String reminderTime,
                           @NonNull String timezone) {
        this.experienceLevel = experienceLevel;
        this.preferredLanguageId = preferredLanguageId;
        this.preferredLanguageName = preferredLanguageName;
        this.challengeDifficulty = challengeDifficulty;
        this.reminderEnabled = reminderEnabled;
        this.reminderTime = reminderTime;
        this.timezone = timezone;
    }

    @NonNull
    public String getExperienceLevel() {
        return experienceLevel;
    }

    @Nullable
    public String getPreferredLanguageId() {
        return preferredLanguageId;
    }

    @Nullable
    public String getPreferredLanguageName() {
        return preferredLanguageName;
    }

    @NonNull
    public String getChallengeDifficulty() {
        return challengeDifficulty;
    }

    public boolean isReminderEnabled() {
        return reminderEnabled;
    }

    @Nullable
    public String getReminderTime() {
        return reminderTime;
    }

    @NonNull
    public String getTimezone() {
        return timezone;
    }
}
