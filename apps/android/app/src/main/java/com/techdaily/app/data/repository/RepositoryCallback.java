package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

/** Receives the result of a repository operation on the main thread. */
public interface RepositoryCallback<T> {
    void onResult(@NonNull RepositoryResult<T> result);
}
