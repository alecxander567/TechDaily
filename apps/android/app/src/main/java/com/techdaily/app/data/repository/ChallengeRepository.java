package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.remote.ApiErrorParser;
import com.techdaily.app.data.remote.ApiService;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;

import java.util.List;
import java.util.function.Function;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Challenge delivery, hints, reference solutions, and saved attempts. */
public final class ChallengeRepository {

    private static final String NETWORK_ERROR =
            "Could not reach the server. Check your connection and try again.";

    private final ApiService api;

    public ChallengeRepository(@NonNull ApiService api) {
        this.api = api;
    }

    public void getTodayContent(@NonNull RepositoryCallback<Challenge> callback) {
        enqueue(api.getTodayContent(), callback, body -> {
            ApiDtos.DailyContent daily = body.dailyContent;
            return daily != null && daily.challenge != null
                    ? Mappers.toChallenge(daily.challenge)
                    : null;
        });
    }

    public void getChallenges(int page, int limit,
                              @NonNull RepositoryCallback<List<Challenge>> callback) {
        enqueue(api.getChallenges(page, limit), callback,
                body -> Mappers.toChallenges(body.items));
    }

    public void getChallenge(@NonNull String challengeId,
                             @NonNull RepositoryCallback<Challenge> callback) {
        enqueue(api.getChallenge(challengeId), callback,
                body -> Mappers.toChallenge(body.challenge));
    }

    public void getHints(@NonNull String challengeId,
                         @NonNull RepositoryCallback<List<ChallengeHint>> callback) {
        enqueue(api.getHints(challengeId), callback,
                body -> Mappers.toHints(body.hints));
    }

    public void getReferenceSolution(@NonNull String challengeId, @Nullable String languageId,
                                     @NonNull RepositoryCallback<String> callback) {
        enqueue(api.getSolution(challengeId, languageId), callback,
                body -> body.solution != null ? body.solution : "");
    }

    public void getAttempts(@NonNull String challengeId,
                            @NonNull RepositoryCallback<List<ChallengeAttempt>> callback) {
        enqueue(api.getAttempts(challengeId), callback,
                body -> Mappers.toAttempts(body.attempts));
    }

    public void saveAttempt(@NonNull String challengeId, @NonNull String languageId,
                            @NonNull String solutionText,
                            @NonNull RepositoryCallback<ChallengeAttempt> callback) {
        ApiDtos.SaveAttemptRequest request = new ApiDtos.SaveAttemptRequest();
        request.languageId = languageId;
        request.solutionText = solutionText;
        enqueue(api.saveAttempt(challengeId, request), callback,
                body -> Mappers.toAttempt(body.attempt));
    }

    public void completeChallenge(@NonNull String challengeId, @NonNull String languageId,
                                  @NonNull RepositoryCallback<ChallengeAttempt> callback) {
        ApiDtos.CompleteChallengeRequest request = new ApiDtos.CompleteChallengeRequest();
        request.languageId = languageId;
        enqueue(api.completeChallenge(challengeId, request), callback,
                body -> Mappers.toAttempt(body.attempt));
    }

    public void getAttemptHistory(int page, int limit,
                                  @NonNull RepositoryCallback<List<ChallengeAttempt>> callback) {
        enqueue(api.getAttemptHistory(page, limit), callback,
                body -> Mappers.toAttempts(body.items));
    }

    /**
     * Runs a Retrofit call and maps a successful body before delivering it. The
     * mapper may return null to represent an intentionally empty response.
     */
    private <D, T> void enqueue(@NonNull Call<D> call, @NonNull RepositoryCallback<T> callback,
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
}
