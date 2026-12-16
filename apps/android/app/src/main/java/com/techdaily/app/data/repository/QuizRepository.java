package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizResult;

import java.util.ArrayList;
import java.util.Map;

/** Quiz attempt lifecycle: start/resume an attempt and submit answers. */
public final class QuizRepository {

    private final ApiService api;

    public QuizRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void startAttempt(@NonNull String insightId,
                             @NonNull RepositoryCallback<QuizAttempt> callback) {
        RemoteCalls.enqueue(api.startQuizAttempt(insightId), callback,
                body -> Mappers.toQuizAttempt(body.attempt));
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
