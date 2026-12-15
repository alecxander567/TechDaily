package com.techdaily.app.ui.home;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentHomeBinding;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.ui.news.NewsAdapter;
import com.techdaily.app.viewmodel.HomeViewModel;

public class HomeFragment extends Fragment {

    private static final String ARG_CHALLENGE_ID = "challengeId";
    private static final String ARG_INSIGHT_ID = "insightId";

    @Nullable
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private NewsAdapter newsAdapter;

    @Nullable
    private Challenge todayChallenge;
    @Nullable
    private Insight todayInsight;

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
        binding.todayOpenButton.setOnClickListener(clicked -> openTodayChallenge());
        binding.todayInsightOpenButton.setOnClickListener(clicked -> openTodayInsight());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.todayProgress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            if (isLoading) {
                binding.todayEmpty.setVisibility(View.GONE);
                binding.todayError.setVisibility(View.GONE);
                binding.todayInsightEmpty.setVisibility(View.GONE);
                binding.insightError.setVisibility(View.GONE);
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.todayError.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.todayError.setText(message);
            binding.insightError.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.insightError.setText(message);
        });
        viewModel.getTodayChallenge().observe(getViewLifecycleOwner(), this::renderToday);
        viewModel.getTodayInsight().observe(getViewLifecycleOwner(), this::renderTodayInsight);

        viewModel.getNewsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.newsProgress.setVisibility(
                        Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getNewsError().observe(getViewLifecycleOwner(), message -> {
            binding.newsError.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.newsError.setText(message);
        });
        viewModel.getNews().observe(getViewLifecycleOwner(), news -> {
            newsAdapter.submitList(news);
            binding.newsEmpty.setVisibility(
                    news == null || news.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    private void renderToday(@Nullable Challenge challenge) {
        if (binding == null) {
            return;
        }
        todayChallenge = challenge;
        boolean hasChallenge = challenge != null;
        binding.todayTitle.setVisibility(hasChallenge ? View.VISIBLE : View.GONE);
        binding.todayMeta.setVisibility(hasChallenge ? View.VISIBLE : View.GONE);
        binding.todayOpenButton.setVisibility(hasChallenge ? View.VISIBLE : View.GONE);
        binding.todayEmpty.setVisibility(hasChallenge ? View.GONE : View.VISIBLE);

        if (challenge == null) {
            return;
        }

        binding.todayTitle.setText(challenge.getTitle());
        binding.todayMeta.setText(requireContext().getString(
                R.string.challenge_meta,
                challenge.getDifficulty(),
                challenge.getCategory(),
                getResources().getQuantityString(
                        R.plurals.hints_count,
                        challenge.getHintsCount(),
                        challenge.getHintsCount())));
    }

    private void openTodayChallenge() {
        if (todayChallenge == null) {
            return;
        }
        Bundle arguments = new Bundle();
        arguments.putString(ARG_CHALLENGE_ID, todayChallenge.getId());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_homeFragment_to_challengeDetailFragment, arguments);
    }

    private void renderTodayInsight(@Nullable Insight insight) {
        if (binding == null) {
            return;
        }
        todayInsight = insight;
        boolean hasInsight = insight != null;
        binding.todayInsightTitle.setVisibility(hasInsight ? View.VISIBLE : View.GONE);
        binding.todayInsightMeta.setVisibility(hasInsight ? View.VISIBLE : View.GONE);
        binding.todayInsightOpenButton.setVisibility(hasInsight ? View.VISIBLE : View.GONE);
        binding.todayInsightEmpty.setVisibility(hasInsight ? View.GONE : View.VISIBLE);

        if (insight == null) {
            return;
        }

        binding.todayInsightTitle.setText(insight.getTitle());
        binding.todayInsightMeta.setText(requireContext().getString(
                R.string.insight_meta,
                insight.getCategory().getName(),
                getResources().getQuantityString(
                        R.plurals.minutes_read,
                        insight.getEstimatedReadMinutes(),
                        insight.getEstimatedReadMinutes())));
    }

    private void openTodayInsight() {
        if (todayInsight == null) {
            return;
        }
        Bundle arguments = new Bundle();
        arguments.putString(ARG_INSIGHT_ID, todayInsight.getId());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_homeFragment_to_insightDetailFragment, arguments);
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
            Toast.makeText(requireContext(), R.string.no_browser_error, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
