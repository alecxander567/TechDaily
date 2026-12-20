package com.techdaily.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/** Pure form validation shared by the auth ViewModel and unit tests. */
public final class FormValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private FormValidator() {
    }

    @Nullable
    public static String login(@NonNull String email, @NonNull String password) {
        if (email.trim().isEmpty()) {
            return "Email is required";
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "Enter a valid email address";
        }
        if (password.isEmpty()) {
            return "Password is required";
        }
        return null;
    }

    @Nullable
    public static String registration(@NonNull String displayName, @NonNull String email,
                                      @NonNull String password, @NonNull String confirmPassword) {
        if (displayName.trim().isEmpty()) {
            return "Display name is required";
        }
        String loginError = login(email, password);
        if (loginError != null) {
            return loginError;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters";
        }
        if (!password.equals(confirmPassword)) {
            return "Passwords do not match";
        }
        return null;
    }
}
