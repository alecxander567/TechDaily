package com.techdaily.app.data.remote;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.techdaily.app.BuildConfig;
import com.techdaily.app.data.local.TokenStorage;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Builds and owns the single Retrofit stack for the app. */
public final class ApiClient {

    private static final long CONNECT_TIMEOUT_SECONDS = 15;
    // On-demand daily content generation can take a while; also covers the
    // server's cold start on free hosting.
    private static final long READ_TIMEOUT_SECONDS = 90;

    private static ApiService apiService;
    private static TokenStorage tokenStorage;

    private ApiClient() {
    }

    public static synchronized void init(@NonNull Context context) {
        if (apiService != null) {
            return;
        }

        ServerWakeManager.init(context.getApplicationContext());
        tokenStorage = new TokenStorage(context.getApplicationContext());
        Gson gson = new Gson();
        OkHttpClient.Builder baseBuilder = new OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                // Any answered request proves the backend is awake, even an error.
                .addInterceptor(chain -> {
                    okhttp3.Response response = chain.proceed(chain.request());
                    ServerWakeManager.markServerContact();
                    return response;
                });
        // Debug builds only: request/response lines in Logcat ("TechDailyHttp")
        // make local API failures diagnosable without exposing anything in release.
        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor(
                    message -> Log.d("TechDailyHttp", message));
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
            baseBuilder.addInterceptor(logging);
        }
        OkHttpClient baseClient = baseBuilder.build();

        Retrofit baseRetrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(baseClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();
        ApiService refreshApi = baseRetrofit.create(ApiService.class);

        OkHttpClient authenticatedClient = baseClient.newBuilder()
                .addInterceptor(new AuthInterceptor(tokenStorage))
                .authenticator(new TokenAuthenticator(tokenStorage, refreshApi))
                .build();

        apiService = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(authenticatedClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService.class);
    }

    @NonNull
    public static ApiService api() {
        if (apiService == null) {
            throw new IllegalStateException("ApiClient has not been initialized");
        }
        return apiService;
    }

    @NonNull
    public static TokenStorage tokenStorage() {
        if (tokenStorage == null) {
            throw new IllegalStateException("ApiClient has not been initialized");
        }
        return tokenStorage;
    }
}
