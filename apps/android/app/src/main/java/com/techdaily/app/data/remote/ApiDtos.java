package com.techdaily.app.data.remote;

import java.util.List;

/**
 * Wire format for the TechDaily REST API. These classes only carry data; the
 * repository layer maps them to domain models.
 */
public final class ApiDtos {

    private ApiDtos() {
    }

    public static final class Tokens {
        public String accessToken;
        public String refreshToken;
        public String tokenType;
        public String expiresIn;
    }

    public static final class Language {
        public String id;
        public String name;
        public String slug;
    }

    public static final class Preferences {
        public String experienceLevel;
        public String preferredLanguageId;
        public Language preferredLanguage;
        public String challengeDifficulty;
        public boolean reminderEnabled;
        public String reminderTime;
        public String timezone;
    }

    public static final class User {
        public String id;
        public String email;
        public String displayName;
        public String role;
        public String createdAt;
        public String updatedAt;
        public Preferences preferences;
    }

    public static final class AuthResponse {
        public User user;
        public Tokens tokens;
    }

    public static final class UserResponse {
        public User user;
    }

    public static final class PreferencesResponse {
        public Preferences preferences;
    }

    public static final class LanguagesResponse {
        public List<Language> languages;
    }

    public static final class ErrorDetail {
        public String code;
        public String message;
    }

    public static final class ErrorBody {
        public ErrorDetail error;
    }

    public static final class LoginRequest {
        public String email;
        public String password;
    }

    public static final class RegisterRequest {
        public String email;
        public String password;
        public String displayName;
    }

    public static final class RefreshRequest {
        public String refreshToken;
    }

    public static final class UpdateProfileRequest {
        public String displayName;
    }

    public static final class UpdatePreferencesRequest {
        public String experienceLevel;
        public String preferredLanguageId;
        public String challengeDifficulty;
        public Boolean reminderEnabled;
        public String reminderTime;
        public String timezone;
    }
}
