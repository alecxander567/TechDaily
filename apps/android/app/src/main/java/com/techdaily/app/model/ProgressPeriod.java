package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Activity counts for one date range (a week or a month). */
public final class ProgressPeriod {

    @Nullable
    private final String startDate;
    @Nullable
    private final String endDate;
    private final int activeDays;
    private final int challengesCompleted;
    private final int quizzesCompleted;

    public ProgressPeriod(@Nullable String startDate, @Nullable String endDate, int activeDays,
                          int challengesCompleted, int quizzesCompleted) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.activeDays = activeDays;
        this.challengesCompleted = challengesCompleted;
        this.quizzesCompleted = quizzesCompleted;
    }

    @Nullable
    public String getStartDate() {
        return startDate;
    }

    @Nullable
    public String getEndDate() {
        return endDate;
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

    @NonNull
    @Override
    public String toString() {
        return "ProgressPeriod{activeDays=" + activeDays + "}";
    }
}
