package com.techdaily.app.data.remote;

import androidx.annotation.NonNull;

import com.techdaily.app.data.local.TokenStorage;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Attaches the stored access token to authenticated requests. */
final class AuthInterceptor implements Interceptor {

    private final TokenStorage tokenStorage;

    AuthInterceptor(@NonNull TokenStorage tokenStorage) {
        this.tokenStorage = tokenStorage;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        String accessToken = tokenStorage.getAccessToken();
        if (accessToken == null || isPublicAuthEndpoint(request)) {
            return chain.proceed(request);
        }
        return chain.proceed(request.newBuilder()
                .header("Authorization", "Bearer " + accessToken)
                .build());
    }

    /**
     * These endpoints do not use the access token. Attaching a stale one would
     * make a failed login look like an expired session and trigger a refresh.
     */
    private static boolean isPublicAuthEndpoint(@NonNull Request request) {
        String path = request.url().encodedPath();
        return path.endsWith("/auth/login")
                || path.endsWith("/auth/register")
                || path.endsWith("/auth/refresh")
                || path.endsWith("/auth/logout");
    }
}
