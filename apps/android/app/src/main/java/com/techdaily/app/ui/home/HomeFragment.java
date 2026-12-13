package com.techdaily.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentHomeBinding;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.viewmodel.HomeViewModel;

public class HomeFragment extends Fragment {

    private static final String ARG_CHALLENGE_ID = "challengeId";

    @Nullable
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Nullable
    private Challenge todayChallenge;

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

        binding.libraryCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_challengeListFragment));
        binding.attemptsCard.setOnClickListener(clicked ->
                navigate(R.id.action_homeFragment_to_attemptHistoryFragment));
        binding.todayOpenButton.setOnClickListener(clicked -> openTodayChallenge());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.todayProgress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            if (isLoading) {
                binding.todayEmpty.setVisibility(View.GONE);
                binding.todayError.setVisibility(View.GONE);
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.todayError.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.todayError.setText(message);
        });
        viewModel.getTodayChallenge().observe(getViewLifecycleOwner(), this::renderToday);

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

    private void navigate(int actionId) {
        NavHostFragment.findNavController(this).navigate(actionId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
