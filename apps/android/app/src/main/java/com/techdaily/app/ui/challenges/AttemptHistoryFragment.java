package com.techdaily.app.ui.challenges;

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

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentAttemptHistoryBinding;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.viewmodel.AttemptHistoryViewModel;

public class AttemptHistoryFragment extends Fragment {

    @Nullable
    private FragmentAttemptHistoryBinding binding;
    private AttemptHistoryViewModel viewModel;
    private AttemptAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAttemptHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AttemptHistoryViewModel.class);
        adapter = new AttemptAdapter(new AttemptAdapter.OnAttemptClickListener() {
            @Override
            public void onAttemptClick(@NonNull ChallengeAttempt attempt) {
                String feedback = attempt.getReviewFeedback();
                String solution = attempt.getSolutionText();
                String message;
                if (feedback != null && !feedback.isEmpty()) {
                    message = getString(R.string.attempt_modal_solution, solution)
                            + "\n\n" + getString(R.string.attempt_modal_feedback, feedback);
                } else {
                    message = solution.isEmpty()
                            ? getString(attempt.isCompleted()
                                    ? R.string.attempt_completed_message
                                    : R.string.attempt_in_progress_message)
                            : getString(R.string.attempt_modal_solution, solution);
                }
                String title = attempt.hasReview()
                        ? getString(attempt.isCorrect()
                                ? R.string.solution_correct_title
                                : R.string.solution_incorrect_title)
                        : null;
                MessageDialog.show(AttemptHistoryFragment.this, title, message);
            }

            @Override
            public void onAttemptRetry(@NonNull ChallengeAttempt attempt) {
                Bundle arguments = new Bundle();
                arguments.putString("challengeId", attempt.getChallengeId());
                NavHostFragment.findNavController(AttemptHistoryFragment.this)
                        .navigate(R.id.action_attemptHistoryFragment_to_challengeDetailFragment,
                                arguments);
            }
        });
        binding.attemptList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.attemptList.setAdapter(adapter);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getAttempts().observe(getViewLifecycleOwner(), attempts -> {
            adapter.submitList(attempts);
            binding.emptyText.setVisibility(
                    attempts == null || attempts.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
