package com.techdaily.app.ui.progress;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ViewProgressSectionBinding;
import com.techdaily.app.model.ProgressOverview;
import com.techdaily.app.model.ProgressPeriod;
import com.techdaily.app.model.Streak;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.viewmodel.ProgressViewModel;

/**
 * Binds the reusable progress section (streak, totals, week/month summaries,
 * recent activity) so the Profile and Progress screens render identical data.
 */
public final class ProgressSectionBinder {

    private final Fragment fragment;
    private final ViewProgressSectionBinding binding;
    private final ProgressViewModel viewModel;
    @IdRes
    private final int historyActionId;
    private final ActivityAdapter activityAdapter = new ActivityAdapter();

    public ProgressSectionBinder(@NonNull Fragment fragment,
                                 @NonNull ViewProgressSectionBinding binding,
                                 @NonNull ProgressViewModel viewModel,
                                 @IdRes int historyActionId) {
        this.fragment = fragment;
        this.binding = binding;
        this.viewModel = viewModel;
        this.historyActionId = historyActionId;
    }

    /** Observes the view model and loads the data. Call once per view lifecycle. */
    public void bind() {
        binding.recentList.setLayoutManager(new LinearLayoutManager(fragment.requireContext()));
        binding.recentList.setAdapter(activityAdapter);
        binding.historyButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(fragment).navigate(historyActionId));

        viewModel.getLoading().observe(fragment.getViewLifecycleOwner(), loading ->
                binding.sectionProgress.setVisibility(
                        Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(fragment.getViewLifecycleOwner(),
                message -> MessageDialog.show(fragment, message));
        viewModel.getOverview().observe(fragment.getViewLifecycleOwner(), this::renderOverview);
        viewModel.getRecentActivity().observe(fragment.getViewLifecycleOwner(), activities -> {
            activityAdapter.submitList(activities);
            binding.recentEmpty.setVisibility(
                    activities == null || activities.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    private void renderOverview(@Nullable ProgressOverview overview) {
        if (overview == null) {
            return;
        }

        Streak streak = overview.getStreak();
        binding.streakValue.setText(String.valueOf(streak.getCurrent()));
        binding.streakUnit.setText(fragment.getResources().getQuantityString(
                R.plurals.streak_day_unit, streak.getCurrent()));
        binding.streakMessage.setText(streak.isActiveToday()
                ? R.string.streak_active_today : R.string.streak_inactive_today);
        binding.longestStreak.setText(
                fragment.getString(R.string.streak_longest, streak.getLongest()));

        binding.activeDaysValue.setText(String.valueOf(overview.getActiveDays()));
        binding.challengesValue.setText(String.valueOf(overview.getChallengesCompleted()));
        binding.quizzesValue.setText(String.valueOf(overview.getQuizzesCompleted()));
        Integer average = overview.getQuizAveragePercent();
        binding.quizAverageValue.setText(average != null
                ? fragment.getString(R.string.stat_percent, average)
                : fragment.getString(R.string.stat_none));

        bindPeriod(binding.weekRange, binding.weekActiveDays, binding.weekChallenges,
                binding.weekQuizzes, overview.getThisWeek());
        bindPeriod(binding.monthRange, binding.monthActiveDays, binding.monthChallenges,
                binding.monthQuizzes, overview.getThisMonth());
    }

    private void bindPeriod(@NonNull TextView range,
                            @NonNull TextView activeDays,
                            @NonNull TextView challenges,
                            @NonNull TextView quizzes,
                            @NonNull ProgressPeriod period) {
        range.setText(fragment.getString(R.string.period_range,
                valueOrEmpty(period.getStartDate()), valueOrEmpty(period.getEndDate())));
        activeDays.setText(fragment.getResources().getQuantityString(
                R.plurals.period_active_days, period.getActiveDays(), period.getActiveDays()));
        challenges.setText(fragment.getResources().getQuantityString(
                R.plurals.period_challenges, period.getChallengesCompleted(),
                period.getChallengesCompleted()));
        quizzes.setText(fragment.getResources().getQuantityString(
                R.plurals.period_quizzes, period.getQuizzesCompleted(),
                period.getQuizzesCompleted()));
    }

    @NonNull
    private static String valueOrEmpty(@Nullable String value) {
        return value != null ? value : "";
    }
}
