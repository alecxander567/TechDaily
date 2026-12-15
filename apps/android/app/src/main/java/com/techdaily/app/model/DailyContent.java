package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** The content published for one date: a challenge and an insight, either optional. */
public final class DailyContent {

    private final String date;
    private final String timezonePolicy;
    @Nullable
    private final Challenge challenge;
    @Nullable
    private final Insight insight;

    public DailyContent(@NonNull String date, @NonNull String timezonePolicy,
                        @Nullable Challenge challenge, @Nullable Insight insight) {
        this.date = date;
        this.timezonePolicy = timezonePolicy;
        this.challenge = challenge;
        this.insight = insight;
    }

    @NonNull
    public String getDate() {
        return date;
    }

    @NonNull
    public String getTimezonePolicy() {
        return timezonePolicy;
    }

    @Nullable
    public Challenge getChallenge() {
        return challenge;
    }

    @Nullable
    public Insight getInsight() {
        return insight;
    }
}
