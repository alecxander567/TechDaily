package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Streak, lifetime totals, and week/month summaries from the progress API. */
public final class ProgressOverview {

    @Nullable
    private final String timezone;
    @Nullable
    private final String today;
    @NonNull
    private final Streak streak;
    private final int activeDays;
    private final int challengesCompleted;
    private final int quizzesCompleted;
    @Nullable
    private final Integer quizAveragePercent;
    @NonNull
    private final ProgressPeriod thisWeek;
    @NonNull
    private final ProgressPeriod thisMonth;

    public ProgressOverview(@Nullable String timezone, @Nullable String today,
                            @NonNull Streak streak, int activeDays, int challengesCompleted,
                            int quizzesCompleted, @Nullable Integer quizAveragePercent,
                            @NonNull ProgressPeriod thisWeek, @NonNull ProgressPeriod thisMonth) {
        this.timezone = timezone;
        this.today = today;
        this.streak = streak;
        this.activeDays = activeDays;
        this.challengesCompleted = challengesCompleted;
        this.quizzesCompleted = quizzesCompleted;
        this.quizAveragePercent = quizAveragePercent;
        this.thisWeek = thisWeek;
        this.thisMonth = thisMonth;
    }

    @Nullable
    public String getTimezone() {
        return timezone;
    }

    @Nullable
    public String getToday() {
        return today;
    }

    @NonNull
    public Streak getStreak() {
        return streak;
    }

    public int getActiveDays() {
        return activeDays;
    }

    public int getChallengesCompleted() {
        return challengesCompleted;
    }

    public int getQuizzesCompleted() {
        return quizzesCompleted;
    }

    @Nullable
    public Integer getQuizAveragePercent() {
        return quizAveragePercent;
    }

    @NonNull
    public ProgressPeriod getThisWeek() {
        return thisWeek;
    }

    @NonNull
    public ProgressPeriod getThisMonth() {
        return thisMonth;
    }
}
