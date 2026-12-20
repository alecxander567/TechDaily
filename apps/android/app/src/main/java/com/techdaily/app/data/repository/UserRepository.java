package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;
import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Profile and programming-language access for the signed-in user. */
public final class UserRepository {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";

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
        ApiDtos.UpdateProfileRequest request = new ApiDtos.UpdateProfileRequest();
        request.displayName = displayName;
        updateProfile(request, callback);
    }

    /**
     * Saves the preferred programming language, or clears it with null. The
     * field is a JSON element so an explicit null reaches the API (Gson omits
     * null fields by default).
     */
    public void updatePreferredLanguage(@Nullable String languageId,
                                        @NonNull RepositoryCallback<User> callback) {
        ApiDtos.UpdateProfileRequest request = new ApiDtos.UpdateProfileRequest();
        JsonElement value = languageId != null
                ? new JsonPrimitive(languageId)
                : JsonNull.INSTANCE;
        request.preferredLanguageId = value;
        updateProfile(request, callback);
    }

    private void updateProfile(@NonNull ApiDtos.UpdateProfileRequest request,
                               @NonNull RepositoryCallback<User> callback) {
        api.updateProfile(request).enqueue(new Callback<ApiDtos.UserResponse>() {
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
