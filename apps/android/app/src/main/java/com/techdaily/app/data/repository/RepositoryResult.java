package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Outcome of a repository operation. Exactly one of data/error is set. */
public final class RepositoryResult<T> {

    private final T data;
    private final String error;

    private RepositoryResult(@Nullable T data, @Nullable String error) {
        this.data = data;
        this.error = error;
    }

    @NonNull
    public static <T> RepositoryResult<T> success(@Nullable T data) {
        return new RepositoryResult<>(data, null);
    }

    @NonNull
    public static <T> RepositoryResult<T> failure(@NonNull String error) {
        return new RepositoryResult<>(null, error);
    }

    public boolean isSuccess() {
        return error == null;
    }

    @Nullable
    public T getData() {
        return data;
    }

    @Nullable
    public String getError() {
        return error;
    }
}
