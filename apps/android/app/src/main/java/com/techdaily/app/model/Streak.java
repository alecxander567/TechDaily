package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Consecutive-day summary for the user's own timezone. */
public final class Streak {

    private final int current;
    private final int longest;
    @Nullable
    private final String lastActivityDate;
    private final boolean activeToday;

    public Streak(int current, int longest, @Nullable String lastActivityDate,
                  boolean activeToday) {
        this.current = current;
        this.longest = longest;
        this.lastActivityDate = lastActivityDate;
        this.activeToday = activeToday;
    }

    public int getCurrent() {
        return current;
    }

    public int getLongest() {
        return longest;
    }

    @Nullable
    public String getLastActivityDate() {
        return lastActivityDate;
    }

    public boolean isActiveToday() {
        return activeToday;
    }

    @NonNull
    @Override
    public String toString() {
        return "Streak{current=" + current + ", longest=" + longest + "}";
    }
}
