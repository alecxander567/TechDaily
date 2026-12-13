package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;
import com.techdaily.app.model.UserPreferences;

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
    private static String valueOrEmpty(@Nullable String value) {
        return value != null ? value : "";
    }
}
