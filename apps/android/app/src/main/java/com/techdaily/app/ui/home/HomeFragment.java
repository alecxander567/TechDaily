package com.techdaily.app.ui.home;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentHomeBinding;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.Streak;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.ui.news.NewsAdapter;
import com.techdaily.app.viewmodel.HomeViewModel;

public class HomeFragment extends Fragment {

    @Nullable
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private NewsAdapter newsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        newsAdapter = new NewsAdapter(this::openStory);
        binding.newsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.newsList.setAdapter(newsAdapter);

        binding.libraryCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_challengeListFragment));
        binding.attemptsCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_attemptHistoryFragment));
        binding.insightsCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_insightListFragment));
        binding.bookmarksCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_bookmarkListFragment));
        binding.progressCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_progressFragment));

        viewModel.getStreak().observe(getViewLifecycleOwner(), this::renderStreak);
        viewModel.getStreakError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                renderStreakUnavailable();
            }
        });

        viewModel.getNewsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.newsProgress.setVisibility(
                        Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getNewsError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getNews().observe(getViewLifecycleOwner(), news -> {
            newsAdapter.submitList(news);
            binding.newsEmpty.setVisibility(
                    news == null || news.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    /** Colored flame while the streak is alive, gray once it is not counted. */
    private void renderStreak(@Nullable Streak streak) {
        if (binding == null) {
            return;
        }
        boolean active = streak != null && streak.isActiveToday();
        int color = MaterialColors.getColor(binding.streakFlame,
                active ? androidx.appcompat.R.attr.colorPrimary
                        : com.google.android.material.R.attr.colorOnSurfaceVariant);
        binding.streakFlame.setImageTintList(ColorStateList.valueOf(color));
        binding.streakText.setTextColor(color);

        if (streak == null) {
            binding.streakText.setText(R.string.streak_none);
            binding.streakBest.setVisibility(View.GONE);
            return;
        }

        binding.streakText.setText(getResources().getQuantityString(
                R.plurals.streak_days_label, streak.getCurrent(), streak.getCurrent()));
        binding.streakBest.setVisibility(View.VISIBLE);
        binding.streakBest.setText(getString(R.string.streak_longest, streak.getLongest()));
    }

    private void renderStreakUnavailable() {
        if (binding == null) {
            return;
        }
        int gray = MaterialColors.getColor(binding.streakFlame,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
        binding.streakFlame.setImageTintList(ColorStateList.valueOf(gray));
        binding.streakText.setTextColor(gray);
        binding.streakText.setText(R.string.streak_unavailable);
        binding.streakBest.setVisibility(View.GONE);
    }

    private void navigate(int actionId) {
        NavHostFragment.findNavController(this).navigate(actionId);
    }

    private void openStory(@NonNull NewsItem item) {
        String link = item.getBestLink();
        if (link == null || link.isEmpty()) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
        } catch (ActivityNotFoundException error) {
            MessageDialog.show(this, getString(R.string.no_browser_error));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
