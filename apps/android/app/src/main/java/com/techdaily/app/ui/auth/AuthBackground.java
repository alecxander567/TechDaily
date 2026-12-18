package com.techdaily.app.ui.auth;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Slowly drifts the decorative auth-screen icons so the background feels
 * alive. Animators are cancelled when the fragment view is destroyed.
 */
public final class AuthBackground {

    private static final float DRIFT_DP = 14f;

    private final List<Animator> animators = new ArrayList<>();

    private AuthBackground() {
    }

    @NonNull
    public static AuthBackground start(@NonNull View... icons) {
        AuthBackground background = new AuthBackground();
        if (icons.length == 0) {
            return background;
        }

        float density = icons[0].getResources().getDisplayMetrics().density;
        float drift = DRIFT_DP * density;
        for (int index = 0; index < icons.length; index += 1) {
            ObjectAnimator animator = ObjectAnimator.ofFloat(
                    icons[index], View.TRANSLATION_Y, 0f, -drift, 0f);
            animator.setDuration(3600L + index * 500L);
            animator.setStartDelay(index * 220L);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
            animator.start();
            background.animators.add(animator);
        }
        return background;
    }

    public void stop() {
        for (Animator animator : animators) {
            animator.cancel();
        }
        animators.clear();
    }
}
