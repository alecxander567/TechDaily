package com.techdaily.app.data.remote;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** Extracts a user-facing message from a failed API response. */
public final class ApiErrorParser {

    private static final String GENERIC_ERROR = "Something went wrong. Please try again.";
    private static final Gson GSON = new Gson();

    private ApiErrorParser() {
    }

    @NonNull
    public static String parse(@NonNull Response<?> response) {
        ResponseBody errorBody = response.errorBody();
        if (errorBody != null) {
            try {
                String raw = errorBody.string();
                ApiDtos.ErrorBody parsed = GSON.fromJson(raw, ApiDtos.ErrorBody.class);
                if (parsed != null && parsed.error != null && parsed.error.message != null) {
                    return parsed.error.message;
                }
            } catch (IOException | JsonSyntaxException ignored) {
                // Fall through to the generic message.
            }
        }
        return GENERIC_ERROR;
    }
}
