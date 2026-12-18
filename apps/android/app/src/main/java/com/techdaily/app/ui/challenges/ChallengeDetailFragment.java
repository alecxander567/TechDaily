package com.techdaily.app.ui.challenges;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.techdaily.app.R;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentChallengeDetailBinding;
import com.techdaily.app.databinding.ItemHintBinding;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.ChallengeLanguageVersion;
import com.techdaily.app.viewmodel.ChallengeDetailViewModel;

import java.util.ArrayList;
import java.util.List;

public class ChallengeDetailFragment extends Fragment {

    private static final String ARG_CHALLENGE_ID = "challengeId";

    @Nullable
    private FragmentChallengeDetailBinding binding;
    private ChallengeDetailViewModel viewModel;

    private final List<ChallengeLanguageVersion> versions = new ArrayList<>();
    @Nullable
    private String challengeId;
    @Nullable
    private String lastLanguageId;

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
        binding.saveButton.setOnClickListener(clicked -> viewModel.saveAttempt(
                challengeId, selectedLanguageId(), solutionText()));
        binding.completeButton.setOnClickListener(clicked -> viewModel.completeChallenge(
                challengeId, selectedLanguageId()));
        binding.hintButton.setOnClickListener(clicked -> viewModel.revealNextHint());
        binding.revealSolutionButton.setOnClickListener(clicked -> confirmSolutionReveal());

        // Colors keywords, strings, comments, and numbers while typing, and
        // indents each new line to match the previous one.
        binding.solutionInput.addTextChangedListener(new CodeEditorWatcher(
                ContextCompat.getColor(requireContext(), R.color.td_code_keyword),
                ContextCompat.getColor(requireContext(), R.color.td_code_string),
                ContextCompat.getColor(requireContext(), R.color.td_code_comment),
                ContextCompat.getColor(requireContext(), R.color.td_code_number)));

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getSaving().observe(getViewLifecycleOwner(), saving -> {
            boolean isSaving = Boolean.TRUE.equals(saving);
            binding.progress.setVisibility(isSaving ? View.VISIBLE : View.GONE);
            binding.saveButton.setEnabled(!isSaving);
            binding.completeButton.setEnabled(!isSaving);
            binding.starterCodeButton.setEnabled(!isSaving && !versions.isEmpty());
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getMessage().observe(getViewLifecycleOwner(),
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
            renderAttemptStatus(attempt);
            // Fill the editor with the saved solution unless the user already typed.
            if (attempt != null && solutionText().isEmpty()) {
                binding.solutionInput.setText(attempt.getSolutionText());
            }
        });
        viewModel.getReviewResult().observe(getViewLifecycleOwner(), attempt -> {
            if (attempt == null) {
                return;
            }
            MessageDialog.show(this,
                    getString(attempt.isCorrect()
                            ? R.string.solution_correct_title
                            : R.string.solution_incorrect_title),
                    attempt.getReviewFeedback());
            viewModel.consumeReview();
        });

        viewModel.load(challengeId);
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
        renderAttemptStatus(attempt);
        if (!languageId.equals(lastLanguageId) && attempt != null) {
            binding.solutionInput.setText(attempt.getSolutionText());
        }
        lastLanguageId = languageId;
    }

    private void renderAttemptStatus(@Nullable ChallengeAttempt attempt) {
        if (binding == null) {
            return;
        }
        if (attempt == null) {
            binding.attemptStatus.setVisibility(View.GONE);
            binding.completeButton.setEnabled(true);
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
        binding.completeButton.setEnabled(!attempt.isCompleted());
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
        binding = null;
    }
}
