package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.User;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Profile access for the signed-in user. */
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
}
