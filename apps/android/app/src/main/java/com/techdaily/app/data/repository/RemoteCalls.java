package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiErrorParser;

import java.util.function.Function;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Shared Retrofit call handling for repositories. */
final class RemoteCalls {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";

    private RemoteCalls() {
    }

    /**
     * Runs a Retrofit call and maps a successful body before delivering it. The
     * mapper may return null to represent an intentionally empty response.
     */
    static <D, T> void enqueue(@NonNull Call<D> call, @NonNull RepositoryCallback<T> callback,
                              @NonNull Function<D, T> mapper) {
        call.enqueue(new Callback<D>() {
            @Override
            public void onResponse(@NonNull Call<D> call, @NonNull Response<D> response) {
                D body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(RepositoryResult.success(mapper.apply(body)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<D> call, @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }

    /** Runs a call without a response body, such as DELETE returning 204. */
    static void enqueueAction(@NonNull Call<Void> call,
                              @NonNull RepositoryCallback<Boolean> callback) {
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onResult(RepositoryResult.success(Boolean.TRUE));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }
}
