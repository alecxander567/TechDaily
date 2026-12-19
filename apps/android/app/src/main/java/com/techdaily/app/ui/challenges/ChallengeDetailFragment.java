package com.techdaily.app.ui.challenges;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.techdaily.app.R;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentChallengeDetailBinding;
import com.techdaily.app.databinding.ItemHintBinding;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.ChallengeLanguageVersion;
import com.techdaily.app.model.CodeExecution;
import com.techdaily.app.viewmodel.ChallengeDetailViewModel;

import java.util.ArrayList;
import java.util.List;

public class ChallengeDetailFragment extends Fragment {

    private static final String ARG_CHALLENGE_ID = "challengeId";
    /** Pause after typing before the AI review is requested. */
    private static final long AUTO_REVIEW_DELAY_MS = 1500L;

    @Nullable
    private FragmentChallengeDetailBinding binding;
    private ChallengeDetailViewModel viewModel;

    private final List<ChallengeLanguageVersion> versions = new ArrayList<>();
    @Nullable
    private String challengeId;
    @Nullable
    private String lastLanguageId;
    @Nullable
    private AlertDialog blockingDialog;
    private final Handler autoReviewHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoReviewTask = () -> {
        if (challengeId != null) {
            viewModel.autoReview(challengeId, selectedLanguageId(), solutionText());
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChallengeDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ChallengeDetailViewModel.class);
        challengeId = getArguments() != null
                ? getArguments().getString(ARG_CHALLENGE_ID)
                : null;

        if (challengeId == null) {
            showError(getString(R.string.generic_error));
            return;
        }

        binding.starterCodeButton.setOnClickListener(clicked -> insertStarterCode());
        binding.completeButton.setOnClickListener(clicked -> {
            cancelAutoReview();
            viewModel.markComplete(challengeId, selectedLanguageId(), solutionText());
        });
        binding.runButton.setOnClickListener(clicked ->
                viewModel.runCode(selectedLanguageId(), solutionText()));
        binding.hintButton.setOnClickListener(clicked -> viewModel.revealNextHint());
        binding.revealSolutionButton.setOnClickListener(clicked -> confirmSolutionReveal());

        // Colors keywords, strings, comments, and numbers while typing, and
        // indents each new line to match the previous one.
        binding.solutionInput.addTextChangedListener(new CodeEditorWatcher(
                ContextCompat.getColor(requireContext(), R.color.td_code_keyword),
                ContextCompat.getColor(requireContext(), R.color.td_code_string),
                ContextCompat.getColor(requireContext(), R.color.td_code_comment),
                ContextCompat.getColor(requireContext(), R.color.td_code_number)));

        // A verdict belongs to the text that was reviewed; editing clears the
        // green border until the solution is checked again.
        binding.solutionInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                // No-op.
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                // No-op.
            }

            @Override
            public void afterTextChanged(Editable text) {
                applyRunResult(null);
                clearOutput();
                clearReviewOutput();
                updateCompleteButtonState();
                scheduleAutoReview();
            }
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getSaving().observe(getViewLifecycleOwner(), saving -> {
            boolean isSaving = Boolean.TRUE.equals(saving);
            binding.progress.setVisibility(isSaving ? View.VISIBLE : View.GONE);
            binding.runButton.setEnabled(!isSaving);
            binding.starterCodeButton.setEnabled(!isSaving && !versions.isEmpty());
            updateCompleteButtonState();
        });
        viewModel.getAutoReviewing().observe(getViewLifecycleOwner(), checking -> {
            if (binding == null) {
                return;
            }
            if (Boolean.TRUE.equals(checking)) {
                binding.reviewText.setText(R.string.ai_review_checking);
            } else {
                renderReviewOutput(viewModel.attemptForLanguage(selectedLanguageId()));
            }
        });
        viewModel.getRunning().observe(getViewLifecycleOwner(), running -> {
            boolean isRunning = Boolean.TRUE.equals(running);
            binding.runButton.setText(isRunning
                    ? R.string.running_code_action
                    : R.string.run_code_action);
            binding.runButton.setEnabled(!isRunning);
            if (isRunning) {
                applyRunResult(null);
                showBlockingDialog(R.string.running_code_action);
            } else {
                dismissBlockingDialog();
            }
            updateCompleteButtonState();
        });
        viewModel.getExecutionResult().observe(getViewLifecycleOwner(), execution -> {
            if (execution == null) {
                return;
            }
            applyRunResult(isSuccessfulRun(execution));
            renderExecution(execution);
            viewModel.consumeExecution();
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getChallenge().observe(getViewLifecycleOwner(), this::renderChallenge);
        viewModel.getSelectedLanguageId().observe(getViewLifecycleOwner(),
                this::onLanguageChanged);
        viewModel.getRevealedHints().observe(getViewLifecycleOwner(), this::renderHints);
        viewModel.getRemainingHints().observe(getViewLifecycleOwner(), remaining -> {
            int count = remaining != null ? remaining : 0;
            binding.hintButton.setEnabled(count > 0);
            binding.hintButton.setText(count > 0
                    ? getString(R.string.show_hint_action)
                    : getString(R.string.no_more_hints));
        });
        viewModel.getReferenceSolution().observe(getViewLifecycleOwner(), solution -> {
            boolean hasSolution = solution != null && !solution.isEmpty();
            binding.referenceSolutionText.setVisibility(hasSolution ? View.VISIBLE : View.GONE);
            if (hasSolution) {
                binding.referenceSolutionText.setText(TextUtils.concat(
                        getString(R.string.reference_solution_title), "\n\n", colorized(solution)));
            }
        });
        viewModel.getAttempts().observe(getViewLifecycleOwner(), attempts -> {
            ChallengeAttempt attempt = viewModel.attemptForLanguage(selectedLanguageId());
            // Fill the editor first: setting text resets the border and output.
            if (attempt != null && solutionText().isEmpty()) {
                binding.solutionInput.setText(attempt.getSolutionText());
            }
            renderAttemptStatus(attempt);
        });

        viewModel.load(challengeId);
    }

    private void scheduleAutoReview() {
        autoReviewHandler.removeCallbacks(autoReviewTask);
        if (solutionText().trim().isEmpty()) {
            return;
        }
        autoReviewHandler.postDelayed(autoReviewTask, AUTO_REVIEW_DELAY_MS);
    }

    private void cancelAutoReview() {
        autoReviewHandler.removeCallbacks(autoReviewTask);
    }

    private void renderChallenge(@Nullable Challenge challenge) {
        if (binding == null || challenge == null) {
            return;
        }

        binding.challengeTitle.setText(challenge.getTitle());
        binding.challengeMeta.setText(getString(
                R.string.challenge_meta,
                challenge.getDifficulty(),
                challenge.getCategory(),
                getResources().getQuantityString(
                        R.plurals.hints_count, challenge.getHintsCount(), challenge.getHintsCount())));
        binding.challengeDescription.setText(challenge.getDescription());
        binding.challengeRequirements.setText(
                challenge.getRequirements() != null ? challenge.getRequirements() : "");
        binding.challengeExamples.setText(colorized(challenge.getExamples()));

        versions.clear();
        versions.addAll(challenge.getLanguageVersions());

        binding.starterCodeButton.setEnabled(false);
        binding.hintButton.setVisibility(challenge.getHintsCount() > 0 ? View.VISIBLE : View.GONE);
    }

    /** Renders the language chosen from the user's preference and its saved attempt. */
    private void onLanguageChanged(@Nullable String languageId) {
        if (binding == null) {
            return;
        }
        if (languageId == null) {
            binding.languageText.setText("");
            binding.starterCodeButton.setEnabled(false);
            renderAttemptStatus(null);
            return;
        }

        ChallengeLanguageVersion version = versionFor(languageId);
        binding.languageText.setText(getString(R.string.language_in_use,
                version != null ? version.getLanguage().getName() : ""));
        binding.starterCodeButton.setEnabled(
                version != null && !version.getStarterCode().isEmpty());

        ChallengeAttempt attempt = viewModel.attemptForLanguage(languageId);
        if (!languageId.equals(lastLanguageId) && attempt != null) {
            binding.solutionInput.setText(attempt.getSolutionText());
        }
        renderAttemptStatus(attempt);
        lastLanguageId = languageId;
    }

    private void renderAttemptStatus(@Nullable ChallengeAttempt attempt) {
        if (binding == null) {
            return;
        }
        if (attempt == null) {
            binding.attemptStatus.setVisibility(View.GONE);
            clearReviewOutput();
            updateCompleteButtonState();
            return;
        }

        binding.attemptStatus.setVisibility(View.VISIBLE);
        if (attempt.hasReview()) {
            binding.attemptStatus.setText(attempt.isCorrect()
                    ? R.string.solution_correct_title
                    : R.string.solution_incorrect_title);
            binding.attemptStatus.setTextColor(ContextCompat.getColor(requireContext(),
                    attempt.isCorrect() ? R.color.td_success : R.color.td_red));
        } else {
            binding.attemptStatus.setText(attempt.isCompleted()
                    ? R.string.completed_label
                    : R.string.in_progress_label);
        }
        applyRunResult(null);
        renderReviewOutput(attempt);
        updateCompleteButtonState();
    }

    /**
     * Mark complete is the only submit action, so it stays disabled until there
     * is code to save and no save, review, or run is in flight.
     */
    private void updateCompleteButtonState() {
        if (binding == null) {
            return;
        }
        ChallengeAttempt attempt = viewModel.attemptForLanguage(selectedLanguageId());
        boolean completed = attempt != null && attempt.isCompleted();
        boolean busy = Boolean.TRUE.equals(viewModel.getSaving().getValue())
                || Boolean.TRUE.equals(viewModel.getRunning().getValue());
        binding.completeButton.setEnabled(
                !completed && !busy && !solutionText().trim().isEmpty());
    }

    /** One non-cancelable centered dialog used while code runs. */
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

    /** Renders the sandbox result in the read-only output container. */
    private void renderExecution(@NonNull CodeExecution execution) {
        if (binding == null) {
            return;
        }
        StringBuilder text = new StringBuilder();
        if (execution.isTimedOut()) {
            appendBlock(text, getString(R.string.execution_timed_out));
        }
        if (execution.getExitCode() != null) {
            appendBlock(text, getString(R.string.execution_exit_code, execution.getExitCode()));
        }
        appendBlock(text, execution.getCompileOutput());
        appendBlock(text, execution.getStdout());
        appendBlock(text, execution.getStderr());
        String status = execution.getStatus();
        if (status != null && !"Accepted".equalsIgnoreCase(status)) {
            appendBlock(text, status);
        }
        binding.outputText.setText(text.length() > 0
                ? text.toString()
                : getString(R.string.output_empty));
    }

    /** A run counts as correct when it finished cleanly without error output. */
    private static boolean isSuccessfulRun(@NonNull CodeExecution execution) {
        if (execution.isTimedOut()
                || !execution.getCompileOutput().isEmpty()
                || !execution.getStderr().isEmpty()) {
            return false;
        }
        if (execution.getExitCode() != null && execution.getExitCode() != 0) {
            return false;
        }
        String status = execution.getStatus();
        return status == null || "Accepted".equalsIgnoreCase(status);
    }

    private static void appendBlock(@NonNull StringBuilder builder, @Nullable String block) {
        if (block == null || block.isEmpty()) {
            return;
        }
        if (builder.length() > 0) {
            builder.append("\n");
        }
        builder.append(block);
    }

    private void clearOutput() {
        if (binding == null) {
            return;
        }
        binding.outputText.setText(R.string.output_placeholder);
    }

    /** Renders the AI verdict and feedback in its read-only container. */
    private void renderReviewOutput(@Nullable ChallengeAttempt attempt) {
        if (binding == null) {
            return;
        }
        if (attempt == null || !attempt.hasReview()) {
            if (Boolean.TRUE.equals(viewModel.getAutoReviewing().getValue())) {
                binding.reviewText.setText(R.string.ai_review_checking);
            } else {
                clearReviewOutput();
            }
            return;
        }

        String verdict = getString(attempt.isCorrect()
                ? R.string.solution_correct_title
                : R.string.solution_incorrect_title);
        String feedback = attempt.getReviewFeedback();
        String text = feedback == null || feedback.trim().isEmpty()
                ? verdict
                : verdict + "\n\n" + feedback;

        SpannableStringBuilder styled = new SpannableStringBuilder(text);
        styled.setSpan(
                new ForegroundColorSpan(ContextCompat.getColor(requireContext(),
                        attempt.isCorrect() ? R.color.td_success : R.color.td_red)),
                0,
                verdict.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.reviewText.setText(styled);
    }

    private void clearReviewOutput() {
        if (binding == null) {
            return;
        }
        binding.reviewText.setText(R.string.ai_review_placeholder);
    }

    /** Colors the editor border from the last run: green ok, red failed, null default. */
    private void applyRunResult(@Nullable Boolean correct) {
        if (binding == null) {
            return;
        }
        if (correct != null) {
            ColorStateList color = ColorStateList.valueOf(ContextCompat.getColor(
                    requireContext(), correct ? R.color.td_success : R.color.td_red));
            binding.solutionInputLayout.setBoxStrokeColorStateList(color);
            binding.solutionInputLayout.setHintTextColor(color);
            return;
        }

        ColorStateList stroke = AppCompatResources.getColorStateList(
                requireContext(), R.color.solution_box_stroke);
        ColorStateList hint = AppCompatResources.getColorStateList(
                requireContext(), R.color.solution_hint_text);
        if (stroke != null) {
            binding.solutionInputLayout.setBoxStrokeColorStateList(stroke);
        }
        if (hint != null) {
            binding.solutionInputLayout.setHintTextColor(hint);
        }
    }

    private void renderHints(@Nullable List<ChallengeHint> hints) {
        if (binding == null) {
            return;
        }
        binding.hintsContainer.removeAllViews();
        if (hints == null) {
            return;
        }
        for (ChallengeHint hint : hints) {
            ItemHintBinding hintBinding = ItemHintBinding.inflate(
                    getLayoutInflater(), binding.hintsContainer, false);
            hintBinding.hintText.setText(hint.getContent());
            binding.hintsContainer.addView(hintBinding.getRoot());
        }
    }

    private void insertStarterCode() {
        String starterCode = selectedStarterCode();
        if (starterCode == null) {
            return;
        }
        binding.solutionInput.setText(starterCode);
        binding.solutionInput.setSelection(starterCode.length());
    }

    private void confirmSolutionReveal() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.reveal_solution_title)
                .setMessage(R.string.reveal_solution_message)
                .setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.reveal_action, (dialog, which) -> {
                    if (challengeId != null) {
                        viewModel.revealSolution(challengeId, selectedLanguageId());
                    }
                })
                .show();
    }

    private void showError(@NonNull String message) {
        if (binding != null) {
            binding.errorText.setVisibility(View.VISIBLE);
            binding.errorText.setText(message);
        }
    }

    @Nullable
    private String selectedLanguageId() {
        return viewModel != null ? viewModel.getSelectedLanguageId().getValue() : null;
    }

    @Nullable
    private ChallengeLanguageVersion versionFor(@Nullable String languageId) {
        if (languageId == null) {
            return null;
        }
        for (ChallengeLanguageVersion version : versions) {
            if (languageId.equals(version.getLanguage().getId())) {
                return version;
            }
        }
        return null;
    }

    @Nullable
    private String selectedStarterCode() {
        ChallengeLanguageVersion version = versionFor(selectedLanguageId());
        return version != null ? version.getStarterCode() : null;
    }

    @NonNull
    private CharSequence colorized(@Nullable String code) {
        if (code == null || code.isEmpty()) {
            return "";
        }
        return CodeHighlighter.colorize(code,
                ContextCompat.getColor(requireContext(), R.color.td_code_keyword),
                ContextCompat.getColor(requireContext(), R.color.td_code_string),
                ContextCompat.getColor(requireContext(), R.color.td_code_comment),
                ContextCompat.getColor(requireContext(), R.color.td_code_number));
    }

    @NonNull
    private String solutionText() {
        return binding != null && binding.solutionInput.getText() != null
                ? binding.solutionInput.getText().toString()
                : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelAutoReview();
        dismissBlockingDialog();
        binding = null;
    }
}
