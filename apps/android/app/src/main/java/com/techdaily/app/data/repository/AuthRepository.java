package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.local.TokenStorage;
import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.User;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Coordinates authentication calls with secure token persistence. */
public final class AuthRepository {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";

    private final ApiService api;
    private final TokenStorage tokenStorage;

    public AuthRepository(@NonNull ApiService api, @NonNull TokenStorage tokenStorage) {
        this.api = api;
        this.tokenStorage = tokenStorage;
    }

    public void login(@NonNull String email, @NonNull String password,
                      @NonNull RepositoryCallback<User> callback) {
        ApiDtos.LoginRequest request = new ApiDtos.LoginRequest();
        request.email = email;
        request.password = password;
        handleAuthCall(api.login(request), callback);
    }

    public void register(@NonNull String displayName, @NonNull String email,
                         @NonNull String password, @NonNull RepositoryCallback<User> callback) {
        ApiDtos.RegisterRequest request = new ApiDtos.RegisterRequest();
        request.displayName = displayName;
        request.email = email;
        request.password = password;
        handleAuthCall(api.register(request), callback);
    }

    /**
     * Clears the local session immediately, then asks the server to revoke the
     * refresh token. The user is signed out even if the network call fails.
     */
    public void logout(@NonNull RepositoryCallback<Void> callback) {
        String refreshToken = tokenStorage.getRefreshToken();
        tokenStorage.clear();
        if (refreshToken == null) {
            callback.onResult(RepositoryResult.success(null));
            return;
        }

        ApiDtos.RefreshRequest request = new ApiDtos.RefreshRequest();
        request.refreshToken = refreshToken;
        api.logout(request).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                callback.onResult(RepositoryResult.success(null));
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable error) {
                // The local session is already cleared; revocation is best effort.
                callback.onResult(RepositoryResult.success(null));
            }
        });
    }

    private void handleAuthCall(@NonNull Call<ApiDtos.AuthResponse> call,
                                @NonNull RepositoryCallback<User> callback) {
        call.enqueue(new Callback<ApiDtos.AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.AuthResponse> call,
                                   @NonNull Response<ApiDtos.AuthResponse> response) {
                ApiDtos.AuthResponse body = response.body();
                if (response.isSuccessful() && body != null && body.tokens != null) {
                    tokenStorage.saveTokens(body.tokens.accessToken, body.tokens.refreshToken);
                    callback.onResult(RepositoryResult.success(Mappers.toUser(body.user)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.AuthResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }
}
