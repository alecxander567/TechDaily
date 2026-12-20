package com.techdaily.app.data.remote;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;

import com.techdaily.app.BuildConfig;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Detects when the backend may have spun down after inactivity and pings it
 * until it answers. Free hosting instances sleep after roughly fifteen
 * minutes, so a cold start can take up to a minute.
 *
 * <p>All state is touched on the main thread; the ping itself runs on OkHttp's
 * dispatcher. Concurrent callers share a single ping loop.
 */
public final class ServerWakeManager {

    public interface Callback {
        void onAwake();

        void onFailed();
    }

    /** Matches the idle spin-down window of the hosting provider. */
    static final long IDLE_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(15);
    private static final long PING_INTERVAL_MS = 2000L;
    private static final long WAKE_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(120);
    private static final long PING_TIMEOUT_SECONDS = 20L;

    private static final String PREFS_NAME = "server_wake";
    private static final String KEY_LAST_CONTACT = "last_contact";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .callTimeout(PING_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build();
    private static final List<Callback> WAITERS = new ArrayList<>();

    private static SharedPreferences preferences;
    private static boolean waking;
    private static long deadline;

    private ServerWakeManager() {
    }

    public static void init(@NonNull Context context) {
        if (preferences == null) {
            preferences = context.getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    /** Records that the backend answered, so the next action does not wake it. */
    public static void markServerContact() {
        if (preferences != null) {
            preferences.edit().putLong(KEY_LAST_CONTACT, System.currentTimeMillis()).apply();
        }
    }

    /** True when the backend may have slept since the last successful contact. */
    public static boolean needsWake() {
        long lastContact = preferences != null
                ? preferences.getLong(KEY_LAST_CONTACT, 0L)
                : 0L;
        return isIdle(lastContact, System.currentTimeMillis(), IDLE_TIMEOUT_MS);
    }

    static boolean isIdle(long lastContactAt, long now, long timeoutMs) {
        return lastContactAt <= 0L || now - lastContactAt >= timeoutMs;
    }

    /**
     * Pings the backend until it answers or the timeout expires. Callbacks run
     * on the main thread. Must be called from the main thread.
     */
    public static void wake(@NonNull Callback callback) {
        if (!needsWake()) {
            callback.onAwake();
            return;
        }
        WAITERS.add(callback);
        if (waking) {
            return;
        }
        waking = true;
        deadline = SystemClock.elapsedRealtime() + WAKE_TIMEOUT_MS;
        ping();
    }

    private static void ping() {
        Request request = new Request.Builder().url(healthUrl()).get().build();
        CLIENT.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException error) {
                MAIN.post(ServerWakeManager::retryOrFail);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                response.close();
                MAIN.post(() -> {
                    markServerContact();
                    finish(true);
                });
            }
        });
    }

    private static void retryOrFail() {
        if (SystemClock.elapsedRealtime() >= deadline) {
            finish(false);
            return;
        }
        MAIN.postDelayed(ServerWakeManager::ping, PING_INTERVAL_MS);
    }

    private static void finish(boolean awake) {
        waking = false;
        List<Callback> waiters = new ArrayList<>(WAITERS);
        WAITERS.clear();
        for (Callback waiter : waiters) {
            if (awake) {
                waiter.onAwake();
            } else {
                waiter.onFailed();
            }
        }
    }

    @NonNull
    private static HttpUrl healthUrl() {
        return HttpUrl.get(BuildConfig.API_BASE_URL)
                .newBuilder()
                .encodedPath("/health")
                .query(null)
                .build();
    }
}
