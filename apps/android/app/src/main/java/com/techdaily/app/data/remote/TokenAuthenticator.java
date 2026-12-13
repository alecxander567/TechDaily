package com.techdaily.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.local.TokenStorage;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Call;

/**
 * Refreshes the access token once when an authenticated request is rejected
 * with 401, then retries the original request. Runs on an OkHttp worker thread.
 */
final class TokenAuthenticator implements Authenticator {

    private static final Object REFRESH_LOCK = new Object();
    private static final String BEARER = "Bearer ";

    private final TokenStorage tokenStorage;
    private final ApiService refreshApi;

    TokenAuthenticator(@NonNull TokenStorage tokenStorage, @NonNull ApiService refreshApi) {
        this.tokenStorage = tokenStorage;
        this.refreshApi = refreshApi;
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) {
        String authorization = response.request().header("Authorization");
        if (authorization == null || responseCount(response) >= 2) {
            return null;
        }

        synchronized (REFRESH_LOCK) {
            String currentAccessToken = tokenStorage.getAccessToken();
            if (currentAccessToken != null && !authorization.equals(BEARER + currentAccessToken)) {
                // Another request already refreshed the session.
                return retry(response, currentAccessToken);
            }

            String refreshToken = tokenStorage.getRefreshToken();
            if (refreshToken == null) {
                return null;
            }

            ApiDtos.RefreshRequest body = new ApiDtos.RefreshRequest();
            body.refreshToken = refreshToken;
            Call<ApiDtos.AuthResponse> call = refreshApi.refresh(body);
            try {
                retrofit2.Response<ApiDtos.AuthResponse> refreshResponse = call.execute();
                ApiDtos.AuthResponse refreshed = refreshResponse.body();
                if (!refreshResponse.isSuccessful() || refreshed == null || refreshed.tokens == null) {
                    tokenStorage.clear();
                    return null;
                }
                tokenStorage.saveTokens(refreshed.tokens.accessToken, refreshed.tokens.refreshToken);
                return retry(response, refreshed.tokens.accessToken);
            } catch (IOException error) {
                // Keep the session: the server may be temporarily unreachable.
                return null;
            }
        }
    }

    @NonNull
    private static Request retry(@NonNull Response response, @NonNull String accessToken) {
        return response.request().newBuilder()
                .header("Authorization", BEARER + accessToken)
                .build();
    }

    private static int responseCount(@NonNull Response response) {
        int count = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }
}
