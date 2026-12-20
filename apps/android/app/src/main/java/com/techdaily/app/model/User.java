package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Authenticated user profile shown in the app. */
public final class User {

    private final String id;
    private final String email;
    private final String displayName;
    private final String role;
    @Nullable
    private final String preferredLanguageId;

    public User(@NonNull String id, @NonNull String email, @NonNull String displayName,
                @NonNull String role, @Nullable String preferredLanguageId) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.role = role;
        this.preferredLanguageId = preferredLanguageId;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getEmail() {
        return email;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    @NonNull
    public String getRole() {
        return role;
    }

    @Nullable
    public String getPreferredLanguageId() {
        return preferredLanguageId;
    }
}
