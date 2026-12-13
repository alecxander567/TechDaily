package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;
import com.techdaily.app.model.UserPreferences;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Profile, preferences, and language catalog access. */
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

    public void getPreferences(@NonNull RepositoryCallback<UserPreferences> callback) {
        api.getPreferences().enqueue(new Callback<ApiDtos.PreferencesResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.PreferencesResponse> call,
                                   @NonNull Response<ApiDtos.PreferencesResponse> response) {
                ApiDtos.PreferencesResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(
                            RepositoryResult.success(Mappers.toPreferences(body.preferences)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.PreferencesResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }

    public void updatePreferences(@NonNull ApiDtos.UpdatePreferencesRequest request,
                                  @NonNull RepositoryCallback<UserPreferences> callback) {
        api.updatePreferences(request).enqueue(new Callback<ApiDtos.PreferencesResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.PreferencesResponse> call,
                                   @NonNull Response<ApiDtos.PreferencesResponse> response) {
                ApiDtos.PreferencesResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(
                            RepositoryResult.success(Mappers.toPreferences(body.preferences)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.PreferencesResponse> call,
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
                    for (ApiDtos.Language language : Mappers.safeLanguages(body.languages)) {
                        languages.add(Mappers.toLanguage(language));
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
