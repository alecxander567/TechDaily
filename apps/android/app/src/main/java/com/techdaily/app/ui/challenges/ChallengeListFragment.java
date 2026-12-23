package com.techdaily.app.ui.challenges;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.R;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentChallengeListBinding;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.viewmodel.ChallengeListViewModel;

public class ChallengeListFragment extends Fragment {

    private static final String ARG_CHALLENGE_ID = "challengeId";

    @Nullable
    private FragmentChallengeListBinding binding;
    private ChallengeListViewModel viewModel;
    private ChallengeAdapter adapter;
    private AlertDialog blockingDialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChallengeListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ChallengeListViewModel.class);

        adapter = new ChallengeAdapter(this::openChallenge);
        binding.challengeList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.challengeList.setAdapter(adapter);

        binding.attemptsButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_challengeListFragment_to_attemptHistoryFragment));
        binding.generateButton.setOnClickListener(clicked -> viewModel.generateToday());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getGenerating().observe(getViewLifecycleOwner(), generating -> {
            boolean busy = Boolean.TRUE.equals(generating);
            binding.generateButton.setEnabled(!busy);
            binding.generateButton.setText(busy
                    ? R.string.generating_challenge_action
                    : R.string.generate_challenge_action);
            if (busy) {
                showBlockingDialog(R.string.generating_challenge_action);
            } else {
                dismissBlockingDialog();
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getTodayChallenge().observe(getViewLifecycleOwner(), this::renderToday);
        viewModel.getChallenges().observe(getViewLifecycleOwner(), challenges -> {
            adapter.submitList(challenges);
            binding.emptyText.setVisibility(
                    challenges == null || challenges.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    private void renderToday(@Nullable Challenge challenge) {
        if (binding == null) {
            return;
        }
        boolean hasChallenge = challenge != null;
        binding.todayCard.setVisibility(hasChallenge ? View.VISIBLE : View.GONE);
        binding.noTodayText.setVisibility(hasChallenge ? View.GONE : View.VISIBLE);
        binding.generateButton.setVisibility(hasChallenge ? View.GONE : View.VISIBLE);
        if (challenge == null) {
            return;
        }

        binding.todayTitle.setText(challenge.getTitle());
        binding.todayMeta.setText(requireContext().getString(
                R.string.challenge_meta,
                challenge.getDifficulty(),
                challenge.getCategory(),
                getResources().getQuantityString(
                        R.plurals.hints_count, challenge.getHintsCount(), challenge.getHintsCount())));
        binding.todayOpenButton.setOnClickListener(clicked -> openChallenge(challenge));
    }

    private void openChallenge(@NonNull Challenge challenge) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_CHALLENGE_ID, challenge.getId());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_challengeListFragment_to_challengeDetailFragment, arguments);
    }

    /** One non-cancelable centered dialog used while the AI generates content. */
    private void showBlockingDialog(@StringRes int messageRes) {
        if (blockingDialog != null || !isAdded()) {
            return;
        }
        View content = getLayoutInflater().inflate(R.layout.dialog_review_loading, null);
        TextView message = content.findViewById(R.id.reviewMessage);
        message.setText(messageRes);
        blockingDialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content)
                .setCancelable(false)
                .create();
        blockingDialog.show();
    }

    private void dismissBlockingDialog() {
        if (blockingDialog != null) {
            blockingDialog.dismiss();
            blockingDialog = null;
        }
    }

    @Override
    public void onDestroyView() {
        dismissBlockingDialog();
        super.onDestroyView();
        binding = null;
    }
}
