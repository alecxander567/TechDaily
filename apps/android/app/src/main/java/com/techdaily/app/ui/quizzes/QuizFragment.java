package com.techdaily.app.ui.quizzes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.techdaily.app.R;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentQuizBinding;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizResult;
import com.techdaily.app.viewmodel.QuizViewModel;

public class QuizFragment extends Fragment {

    private static final String ARG_INSIGHT_ID = "insightId";

    @Nullable
    private FragmentQuizBinding binding;
    private QuizViewModel viewModel;
    private QuizQuestionAdapter questionAdapter;
    private QuizResultAdapter resultAdapter;
    @Nullable
    private String insightId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentQuizBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(QuizViewModel.class);
        insightId = getArguments() != null ? getArguments().getString(ARG_INSIGHT_ID) : null;

        if (insightId == null) {
            showError(getString(R.string.generic_error));
            return;
        }

        questionAdapter = new QuizQuestionAdapter((questionId, optionId) -> {
            viewModel.selectOption(questionId, optionId);
            updateSubmitState();
        });
        resultAdapter = new QuizResultAdapter();

        binding.questionList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.questionList.setAdapter(questionAdapter);
        binding.resultList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.resultList.setAdapter(resultAdapter);

        binding.submitButton.setOnClickListener(clicked -> viewModel.submit());
        binding.retryButton.setOnClickListener(clicked -> viewModel.restart(insightId));
        binding.unavailableRetryButton.setOnClickListener(clicked -> viewModel.restart(insightId));

        viewModel.getLoading().observe(getViewLifecycleOwner(), this::renderBusy);
        viewModel.getSubmitting().observe(getViewLifecycleOwner(), submitting -> {
            renderBusy(Boolean.TRUE.equals(submitting)
                    || Boolean.TRUE.equals(viewModel.getLoading().getValue()));
            updateSubmitState();
        });
        viewModel.getUnavailable().observe(getViewLifecycleOwner(), unavailable -> {
            boolean isUnavailable = Boolean.TRUE.equals(unavailable);
            binding.quizUnavailableSection.setVisibility(isUnavailable ? View.VISIBLE : View.GONE);
            if (isUnavailable) {
                binding.questionList.setVisibility(View.GONE);
                binding.submitButton.setVisibility(View.GONE);
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getAttempt().observe(getViewLifecycleOwner(), this::renderAttempt);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::renderResult);
        viewModel.getScoreDialog().observe(getViewLifecycleOwner(), this::showScoreDialog);

        viewModel.ensureStarted(insightId);
    }

    private void renderBusy(boolean busy) {
        if (binding != null) {
            binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        }
    }

    private void renderAttempt(@Nullable QuizAttempt attempt) {
        if (binding == null || attempt == null) {
            return;
        }
        binding.quizUnavailableSection.setVisibility(View.GONE);
        binding.questionList.setVisibility(View.VISIBLE);
        binding.submitButton.setVisibility(View.VISIBLE);
        questionAdapter.submitList(attempt.getQuestions(), viewModel.getSelections());
        updateSubmitState();
    }

    private void renderResult(@Nullable QuizResult result) {
        if (binding == null) {
            return;
        }

        boolean submitted = result != null;
        binding.resultSection.setVisibility(submitted ? View.VISIBLE : View.GONE);
        binding.questionList.setVisibility(submitted ? View.GONE : View.VISIBLE);
        binding.submitButton.setVisibility(submitted ? View.GONE : View.VISIBLE);

        if (result != null) {
            binding.scoreText.setText(getString(
                    R.string.quiz_score, result.getScore(), result.getTotalQuestions()));
            resultAdapter.submitList(result.getQuestions());
        }
    }

    /** One-shot score modal; consumed so a rotation does not show it again. */
    private void showScoreDialog(@Nullable QuizResult result) {
        if (result == null || binding == null) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.quiz_score_title)
                .setMessage(getString(
                        R.string.quiz_score, result.getScore(), result.getTotalQuestions()))
                .setPositiveButton(R.string.alert_ok_action, (dialog, which) -> dialog.dismiss())
                .show();
        viewModel.consumeScoreDialog();
    }

    private void updateSubmitState() {
        if (binding == null) {
            return;
        }
        boolean busy = Boolean.TRUE.equals(viewModel.getSubmitting().getValue())
                || Boolean.TRUE.equals(viewModel.getLoading().getValue());
        binding.submitButton.setEnabled(!busy && viewModel.isComplete());
    }

    private void showError(@NonNull String message) {
        MessageDialog.show(this, message);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
