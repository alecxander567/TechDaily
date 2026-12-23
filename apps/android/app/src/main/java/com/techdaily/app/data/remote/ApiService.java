package com.techdaily.app.data.remote;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Retrofit contract for the versioned TechDaily REST API. */
public interface ApiService {

    @POST("auth/register")
    Call<ApiDtos.AuthResponse> register(@Body ApiDtos.RegisterRequest request);

    @POST("auth/login")
    Call<ApiDtos.AuthResponse> login(@Body ApiDtos.LoginRequest request);

    @POST("auth/refresh")
    Call<ApiDtos.AuthResponse> refresh(@Body ApiDtos.RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(@Body ApiDtos.RefreshRequest request);

    @GET("auth/me")
    Call<ApiDtos.UserResponse> me();

    @PATCH("users/me")
    Call<ApiDtos.UserResponse> updateProfile(@Body okhttp3.RequestBody body);

    @GET("programming-languages")
    Call<ApiDtos.LanguagesResponse> getLanguages();

    @GET("daily-content/today")
    Call<ApiDtos.DailyContentResponse> getTodayContent();

    @GET("challenges")
    Call<ApiDtos.ChallengeListResponse> getChallenges(@Query("page") int page,
                                                     @Query("limit") int limit);

    @POST("challenges/today/generate")
    Call<ApiDtos.ChallengeDetailResponse> generateTodayChallenge();

    @GET("challenges/{challengeId}")
    Call<ApiDtos.ChallengeDetailResponse> getChallenge(@Path("challengeId") String challengeId);

    @GET("challenges/{challengeId}/hints")
    Call<ApiDtos.HintsResponse> getHints(@Path("challengeId") String challengeId);

    @GET("challenges/{challengeId}/solution")
    Call<ApiDtos.SolutionResponse> getSolution(@Path("challengeId") String challengeId,
                                              @Query("languageId") String languageId);

    @GET("challenges/{challengeId}/attempt")
    Call<ApiDtos.AttemptListResponse> getAttempts(@Path("challengeId") String challengeId);

    @PUT("challenges/{challengeId}/attempt")
    Call<ApiDtos.AttemptResponse> saveAttempt(@Path("challengeId") String challengeId,
                                             @Body ApiDtos.SaveAttemptRequest request);

    @POST("challenges/{challengeId}/complete")
    Call<ApiDtos.AttemptResponse> completeChallenge(@Path("challengeId") String challengeId,
                                                   @Body ApiDtos.CompleteChallengeRequest request);

    @POST("challenges/{challengeId}/review")
    Call<ApiDtos.AttemptResponse> reviewAttempt(@Path("challengeId") String challengeId,
                                               @Body ApiDtos.CompleteChallengeRequest request);

    @GET("challenges/attempts")
    Call<ApiDtos.AttemptHistoryResponse> getAttemptHistory(@Query("page") int page,
                                                          @Query("limit") int limit);

    @GET("insights")
    Call<ApiDtos.InsightListResponse> getInsights(@Query("page") int page,
                                                 @Query("limit") int limit,
                                                 @Query("category") String category);

    @GET("insights/categories")
    Call<ApiDtos.CategoriesResponse> getInsightCategories();

    @POST("insights/today/generate")
    Call<ApiDtos.InsightDetailResponse> generateTodayInsight();

    @GET("insights/{insightId}")
    Call<ApiDtos.InsightDetailResponse> getInsight(@Path("insightId") String insightId);

    @GET("bookmarks")
    Call<ApiDtos.BookmarkListResponse> getBookmarks(@Query("page") int page,
                                                   @Query("limit") int limit);

    @POST("bookmarks")
    Call<ApiDtos.BookmarkResponse> addBookmark(@Body ApiDtos.CreateBookmarkRequest request);

    @DELETE("bookmarks/{bookmarkId}")
    Call<Void> removeBookmark(@Path("bookmarkId") String bookmarkId);

    @GET("news/today")
    Call<ApiDtos.NewsListResponse> getTodayNews();

    @GET("insights/{insightId}/quiz-attempts")
    Call<ApiDtos.QuizAttemptListResponse> getQuizAttempts(@Path("insightId") String insightId,
                                                          @Query("page") int page,
                                                          @Query("limit") int limit);

    @POST("insights/{insightId}/quiz-attempts")
    Call<ApiDtos.QuizAttemptResponse> startQuizAttempt(@Path("insightId") String insightId);

    @GET("quiz-attempts/{attemptId}")
    Call<ApiDtos.QuizResultResponse> getQuizAttempt(@Path("attemptId") String attemptId);

    @POST("quiz-attempts/{attemptId}/submit")
    Call<ApiDtos.QuizResultResponse> submitQuizAttempt(@Path("attemptId") String attemptId,
                                                      @Body ApiDtos.SubmitQuizRequest request);

    @GET("progress/overview")
    Call<ApiDtos.ProgressOverviewResponse> getProgressOverview();

    @GET("progress/history")
    Call<ApiDtos.ProgressHistoryResponse> getProgressHistory(@Query("page") int page,
                                                            @Query("limit") int limit);

    @GET("progress/streak")
    Call<ApiDtos.StreakResponse> getProgressStreak();
}
