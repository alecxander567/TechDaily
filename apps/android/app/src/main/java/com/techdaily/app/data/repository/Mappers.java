package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.ChallengeLanguageVersion;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;
import com.techdaily.app.model.UserPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Maps API DTOs to domain models, tolerating missing fields from the server. */
final class Mappers {

    private static final String UNKNOWN = "Unknown";

    private Mappers() {
    }

    @NonNull
    static User toUser(@Nullable ApiDtos.User dto) {
        if (dto == null) {
            return new User("", "", UNKNOWN, "USER");
        }
        return new User(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.email),
                dto.displayName != null ? dto.displayName : UNKNOWN,
                dto.role != null ? dto.role : "USER");
    }

    @NonNull
    static UserPreferences toPreferences(@Nullable ApiDtos.Preferences dto) {
        if (dto == null) {
            return new UserPreferences("BEGINNER", null, null, "EASY", false, null, "UTC");
        }
        return new UserPreferences(
                dto.experienceLevel != null ? dto.experienceLevel : "BEGINNER",
                dto.preferredLanguageId,
                dto.preferredLanguage != null ? dto.preferredLanguage.name : null,
                dto.challengeDifficulty != null ? dto.challengeDifficulty : "EASY",
                dto.reminderEnabled,
                dto.reminderTime,
                dto.timezone != null ? dto.timezone : "UTC");
    }

    @NonNull
    static ProgrammingLanguage toLanguage(@Nullable ApiDtos.Language dto) {
        if (dto == null) {
            return new ProgrammingLanguage("", UNKNOWN, "");
        }
        return new ProgrammingLanguage(
                valueOrEmpty(dto.id),
                dto.name != null ? dto.name : UNKNOWN,
                valueOrEmpty(dto.slug));
    }

    @NonNull
    static List<ApiDtos.Language> safeLanguages(@Nullable List<ApiDtos.Language> languages) {
        return languages != null ? languages : Collections.emptyList();
    }

    @NonNull
    static Challenge toChallenge(@Nullable ApiDtos.Challenge dto) {
        if (dto == null) {
            return new Challenge("", UNKNOWN, "", "EASY", "", null, null, null, 0, null);
        }
        List<ChallengeLanguageVersion> versions = new ArrayList<>();
        for (ApiDtos.ChallengeLanguageVersion version : safeVersions(dto.languageVersions)) {
            if (version != null) {
                versions.add(new ChallengeLanguageVersion(
                        toLanguage(version.language),
                        valueOrEmpty(version.starterCode)));
            }
        }
        return new Challenge(
                valueOrEmpty(dto.id),
                dto.title != null ? dto.title : UNKNOWN,
                valueOrEmpty(dto.description),
                dto.difficulty != null ? dto.difficulty : "EASY",
                valueOrEmpty(dto.category),
                dto.publishedAt,
                dto.requirements,
                dto.examples,
                dto.hintsCount != null ? dto.hintsCount : 0,
                versions);
    }

    @NonNull
    static ChallengeHint toHint(@Nullable ApiDtos.Hint dto) {
        if (dto == null) {
            return new ChallengeHint("", "", 0);
        }
        return new ChallengeHint(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.content),
                dto.sortOrder != null ? dto.sortOrder : 0);
    }

    @NonNull
    static ChallengeAttempt toAttempt(@Nullable ApiDtos.Attempt dto) {
        if (dto == null) {
            return new ChallengeAttempt("", "", UNKNOWN, "EASY",
                    new ProgrammingLanguage("", UNKNOWN, ""), "", ChallengeAttempt.STATUS_IN_PROGRESS,
                    null, null);
        }
        ApiDtos.ChallengeSummary summary = dto.challenge;
        return new ChallengeAttempt(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.challengeId),
                summary != null && summary.title != null ? summary.title : UNKNOWN,
                summary != null && summary.difficulty != null ? summary.difficulty : "EASY",
                toLanguage(dto.language),
                valueOrEmpty(dto.solutionText),
                dto.status != null ? dto.status : ChallengeAttempt.STATUS_IN_PROGRESS,
                dto.completedAt,
                dto.updatedAt);
    }

    @NonNull
    static List<Challenge> toChallenges(@Nullable List<ApiDtos.Challenge> challenges) {
        List<Challenge> result = new ArrayList<>();
        if (challenges != null) {
            for (ApiDtos.Challenge challenge : challenges) {
                result.add(toChallenge(challenge));
            }
        }
        return result;
    }

    @NonNull
    static List<ChallengeHint> toHints(@Nullable List<ApiDtos.Hint> hints) {
        List<ChallengeHint> result = new ArrayList<>();
        if (hints != null) {
            for (ApiDtos.Hint hint : hints) {
                result.add(toHint(hint));
            }
        }
        return result;
    }

    @NonNull
    static List<ChallengeAttempt> toAttempts(@Nullable List<ApiDtos.Attempt> attempts) {
        List<ChallengeAttempt> result = new ArrayList<>();
        if (attempts != null) {
            for (ApiDtos.Attempt attempt : attempts) {
                result.add(toAttempt(attempt));
            }
        }
        return result;
    }

    @NonNull
    private static List<ApiDtos.ChallengeLanguageVersion> safeVersions(
            @Nullable List<ApiDtos.ChallengeLanguageVersion> versions) {
        return versions != null ? versions : Collections.emptyList();
    }

    @NonNull
    private static String valueOrEmpty(@Nullable String value) {
        return value != null ? value : "";
    }
}
