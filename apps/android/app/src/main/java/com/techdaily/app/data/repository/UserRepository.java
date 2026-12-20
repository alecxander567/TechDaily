package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Profile and programming-language access for the signed-in user. */
public final class UserRepository {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    // serializeNulls keeps an explicit null, which clears the language preference.
    private static final Gson BODY_GSON = new GsonBuilder().serializeNulls().create();

    private final ApiService api;

    public UserRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getMe(@NonNull RepositoryCallback<User> callback) {
        api.me().enqueue(new Callback<ApiDtos.UserResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.UserResponse> call,
                                   @NonNull Response<ApiDtos.UserResponse> response) {
                ApiDtos.UserResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(RepositoryResult.success(Mappers.toUser(body.user)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.UserResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }

    public void updateDisplayName(@NonNull String displayName,
                                  @NonNull RepositoryCallback<User> callback) {
        updateProfile(displayNameBody(displayName), callback);
    }

    /** Saves the preferred programming language, or clears it with null. */
    public void updatePreferredLanguage(@Nullable String languageId,
                                        @NonNull RepositoryCallback<User> callback) {
        updateProfile(preferredLanguageBody(languageId), callback);
    }

    /**
     * Raw JSON bodies keep an explicit null: Gson omits null values by default,
     * which would turn a clear request into an empty object the API rejects.
     */
    @NonNull
    static RequestBody displayNameBody(@NonNull String displayName) {
        JsonObject body = new JsonObject();
        body.addProperty("displayName", displayName);
        return jsonBody(body);
    }

    @NonNull
    static RequestBody preferredLanguageBody(@Nullable String languageId) {
        JsonObject body = new JsonObject();
        body.add("preferredLanguageId",
                languageId != null ? new JsonPrimitive(languageId) : JsonNull.INSTANCE);
        return jsonBody(body);
    }

    @NonNull
    private static RequestBody jsonBody(@NonNull JsonObject body) {
        return RequestBody.create(BODY_GSON.toJson(body), JSON);
    }

    private void updateProfile(@NonNull RequestBody body,
                               @NonNull RepositoryCallback<User> callback) {
        api.updateProfile(body).enqueue(new Callback<ApiDtos.UserResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.UserResponse> call,
                                   @NonNull Response<ApiDtos.UserResponse> response) {
                ApiDtos.UserResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(RepositoryResult.success(Mappers.toUser(body.user)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.UserResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }

    public void getLanguages(@NonNull RepositoryCallback<List<ProgrammingLanguage>> callback) {
        api.getLanguages().enqueue(new Callback<ApiDtos.LanguagesResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.LanguagesResponse> call,
                                   @NonNull Response<ApiDtos.LanguagesResponse> response) {
                ApiDtos.LanguagesResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    List<ProgrammingLanguage> languages = new ArrayList<>();
                    if (body.languages != null) {
                        for (ApiDtos.Language language : body.languages) {
                            languages.add(Mappers.toLanguage(language));
                        }
                    }
                    callback.onResult(RepositoryResult.success(languages));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.LanguagesResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }
}
