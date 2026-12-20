package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Quiz attempt lifecycle: start/resume an attempt, submit answers, restore a result. */
public final class QuizRepository {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";

    private final ApiService api;

    public QuizRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void startAttempt(@NonNull String insightId,
                             @NonNull RepositoryCallback<QuizAttempt> callback) {
        RemoteCalls.enqueue(api.startQuizAttempt(insightId), callback,
                body -> Mappers.toQuizAttempt(body.attempt));
    }

    /**
     * Loads the latest submitted quiz for an insight so reopening the quiz
     * shows the previous score and answers. Succeeds with null data when the
     * user has not taken it yet.
     */
    public void getLatestResult(@NonNull String insightId,
                                @NonNull RepositoryCallback<QuizResult> callback) {
        api.getQuizAttempts(insightId, 1, 1).enqueue(
                new Callback<ApiDtos.QuizAttemptListResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiDtos.QuizAttemptListResponse> call,
                            @NonNull Response<ApiDtos.QuizAttemptListResponse> response) {
                        ApiDtos.QuizAttemptListResponse body = response.body();
                        if (!response.isSuccessful() || body == null) {
                            callback.onResult(
                                    RepositoryResult.failure(ApiErrorParser.parse(response)));
                            return;
                        }
                        List<ApiDtos.QuizAttemptSummary> items = body.items;
                        if (items == null || items.isEmpty() || items.get(0).id == null) {
                            callback.onResult(RepositoryResult.success(null));
                            return;
                        }
                        loadResult(items.get(0).id, callback);
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiDtos.QuizAttemptListResponse> call,
                            @NonNull Throwable error) {
                        callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
                    }
                });
    }

    private void loadResult(@NonNull String attemptId,
                            @NonNull RepositoryCallback<QuizResult> callback) {
        api.getQuizAttempt(attemptId).enqueue(new Callback<ApiDtos.QuizResultResponse>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.QuizResultResponse> call,
                                   @NonNull Response<ApiDtos.QuizResultResponse> response) {
                ApiDtos.QuizResultResponse body = response.body();
                if (response.isSuccessful() && body != null) {
                    callback.onResult(RepositoryResult.success(Mappers.toQuizResult(body.result)));
                } else {
                    callback.onResult(RepositoryResult.failure(ApiErrorParser.parse(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.QuizResultResponse> call,
                                  @NonNull Throwable error) {
                callback.onResult(RepositoryResult.failure(NETWORK_ERROR));
            }
        });
    }

    public void submitAttempt(@NonNull String attemptId,
                              @NonNull Map<String, String> selections,
                              @NonNull RepositoryCallback<QuizResult> callback) {
        ApiDtos.SubmitQuizRequest request = new ApiDtos.SubmitQuizRequest();
        request.responses = new ArrayList<>();
        for (Map.Entry<String, String> selection : selections.entrySet()) {
            ApiDtos.QuizResponseItem item = new ApiDtos.QuizResponseItem();
            item.questionId = selection.getKey();
            item.selectedOptionId = selection.getValue();
            request.responses.add(item);
        }
        RemoteCalls.enqueue(api.submitQuizAttempt(attemptId, request), callback,
                body -> Mappers.toQuizResult(body.result));
    }
}
