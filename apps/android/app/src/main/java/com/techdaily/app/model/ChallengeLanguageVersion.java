package com.techdaily.app.model;

import androidx.annotation.NonNull;

/** Starter code for one programming language of a challenge. */
public final class ChallengeLanguageVersion {

    private final ProgrammingLanguage language;
    private final String starterCode;

    public ChallengeLanguageVersion(@NonNull ProgrammingLanguage language,
                                    @NonNull String starterCode) {
        this.language = language;
        this.starterCode = starterCode;
    }

    @NonNull
    public ProgrammingLanguage getLanguage() {
        return language;
    }

    @NonNull
    public String getStarterCode() {
        return starterCode;
    }
}
