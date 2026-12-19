package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.CodeExecution;

import java.util.List;

/** Challenge delivery, hints, reference solutions, and saved attempts. */
public final class ChallengeRepository {

    private final ApiService api;

    public ChallengeRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getChallenges(int page, int limit,
                              @NonNull RepositoryCallback<List<Challenge>> callback) {
        RemoteCalls.enqueue(api.getChallenges(page, limit), callback,
                body -> Mappers.toChallenges(body.items));
    }

    public void getChallenge(@NonNull String challengeId,
                             @NonNull RepositoryCallback<Challenge> callback) {
        RemoteCalls.enqueue(api.getChallenge(challengeId), callback,
                body -> Mappers.toChallenge(body.challenge));
    }

    public void getHints(@NonNull String challengeId,
                         @NonNull RepositoryCallback<List<ChallengeHint>> callback) {
        RemoteCalls.enqueue(api.getHints(challengeId), callback,
                body -> Mappers.toHints(body.hints));
    }

    public void getReferenceSolution(@NonNull String challengeId, @Nullable String languageId,
                                     @NonNull RepositoryCallback<String> callback) {
        RemoteCalls.enqueue(api.getSolution(challengeId, languageId), callback,
                body -> body.solution != null ? body.solution : "");
    }

    public void getAttempts(@NonNull String challengeId,
                            @NonNull RepositoryCallback<List<ChallengeAttempt>> callback) {
        RemoteCalls.enqueue(api.getAttempts(challengeId), callback,
                body -> Mappers.toAttempts(body.attempts));
    }

    public void saveAttempt(@NonNull String challengeId, @NonNull String languageId,
                            @NonNull String solutionText,
                            @NonNull RepositoryCallback<ChallengeAttempt> callback) {
        ApiDtos.SaveAttemptRequest request = new ApiDtos.SaveAttemptRequest();
        request.languageId = languageId;
        request.solutionText = solutionText;
        RemoteCalls.enqueue(api.saveAttempt(challengeId, request), callback,
                body -> Mappers.toAttempt(body.attempt));
    }

    public void completeChallenge(@NonNull String challengeId, @NonNull String languageId,
                                  @NonNull RepositoryCallback<ChallengeAttempt> callback) {
        ApiDtos.CompleteChallengeRequest request = new ApiDtos.CompleteChallengeRequest();
        request.languageId = languageId;
        RemoteCalls.enqueue(api.completeChallenge(challengeId, request), callback,
                body -> Mappers.toAttempt(body.attempt));
    }

    public void reviewAttempt(@NonNull String challengeId, @NonNull String languageId,
                              @NonNull RepositoryCallback<ChallengeAttempt> callback) {
        ApiDtos.CompleteChallengeRequest request = new ApiDtos.CompleteChallengeRequest();
        request.languageId = languageId;
        RemoteCalls.enqueue(api.reviewAttempt(challengeId, request), callback,
                body -> Mappers.toAttempt(body.attempt));
    }

    public void executeCode(@NonNull String languageId, @NonNull String code,
                            @NonNull RepositoryCallback<CodeExecution> callback) {
        ApiDtos.CodeExecutionRequest request = new ApiDtos.CodeExecutionRequest();
        request.languageId = languageId;
        request.code = code;
        RemoteCalls.enqueue(api.executeCode(request), callback,
                body -> Mappers.toCodeExecution(body.execution));
    }

    public void getAttemptHistory(int page, int limit,
                                  @NonNull RepositoryCallback<List<ChallengeAttempt>> callback) {
        RemoteCalls.enqueue(api.getAttemptHistory(page, limit), callback,
                body -> Mappers.toAttempts(body.items));
    }
}
