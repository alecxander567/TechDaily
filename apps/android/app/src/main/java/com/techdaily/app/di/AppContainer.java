package com.techdaily.app.di;

import android.content.Context;

import androidx.annotation.NonNull;

import com.techdaily.app.data.local.TokenStorage;
import com.techdaily.app.data.remote.ApiClient;
import com.techdaily.app.data.repository.AuthRepository;
import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.data.repository.InsightRepository;
import com.techdaily.app.data.repository.NewsRepository;
import com.techdaily.app.data.repository.ProgressRepository;
import com.techdaily.app.data.repository.QuizRepository;
import com.techdaily.app.data.repository.UserRepository;

/**
 * Minimal application-level container. Initialized once from
 * {@link com.techdaily.app.TechDailyApplication} so ViewModels can obtain
 * repositories without holding a Context reference.
 */
public final class AppContainer {

    private static AppContainer instance;

    private final TokenStorage tokenStorage;
    private final AuthRepository authRepository;
    private final UserRepository userRepository;
    private final ChallengeRepository challengeRepository;
    private final InsightRepository insightRepository;
    private final DailyContentRepository dailyContentRepository;
    private final NewsRepository newsRepository;
    private final QuizRepository quizRepository;
    private final ProgressRepository progressRepository;

    private AppContainer(@NonNull Context applicationContext) {
        ApiClient.init(applicationContext);
        tokenStorage = ApiClient.tokenStorage();
        authRepository = new AuthRepository(ApiClient.api(), tokenStorage);
        userRepository = new UserRepository(ApiClient.api());
        challengeRepository = new ChallengeRepository(ApiClient.api());
        insightRepository = new InsightRepository(ApiClient.api());
        dailyContentRepository = new DailyContentRepository(ApiClient.api());
        newsRepository = new NewsRepository(ApiClient.api());
        quizRepository = new QuizRepository(ApiClient.api());
        progressRepository = new ProgressRepository(ApiClient.api());
    }

    public static synchronized void init(@NonNull Context applicationContext) {
        if (instance == null) {
            instance = new AppContainer(applicationContext.getApplicationContext());
        }
    }

    @NonNull
    public static synchronized AppContainer get() {
        if (instance == null) {
            throw new IllegalStateException("AppContainer has not been initialized");
        }
        return instance;
    }

    @NonNull
    public TokenStorage tokenStorage() {
        return tokenStorage;
    }

    @NonNull
    public AuthRepository authRepository() {
        return authRepository;
    }

    @NonNull
    public UserRepository userRepository() {
        return userRepository;
    }

    @NonNull
    public ChallengeRepository challengeRepository() {
        return challengeRepository;
    }

    @NonNull
    public InsightRepository insightRepository() {
        return insightRepository;
    }

    @NonNull
    public DailyContentRepository dailyContentRepository() {
        return dailyContentRepository;
    }

    @NonNull
    public NewsRepository newsRepository() {
        return newsRepository;
    }

    @NonNull
    public QuizRepository quizRepository() {
        return quizRepository;
    }

    @NonNull
    public ProgressRepository progressRepository() {
        return progressRepository;
    }
}
