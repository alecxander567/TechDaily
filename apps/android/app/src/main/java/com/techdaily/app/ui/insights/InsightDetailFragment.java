package com.techdaily.app.ui.insights;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.R;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentInsightDetailBinding;
import com.techdaily.app.model.Insight;
import com.techdaily.app.viewmodel.InsightDetailViewModel;

public class InsightDetailFragment extends Fragment {

    private static final String ARG_INSIGHT_ID = "insightId";

    @Nullable
    private FragmentInsightDetailBinding binding;
    private InsightDetailViewModel viewModel;
    @Nullable
    private String insightId;
    @Nullable
    private Insight currentInsight;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInsightDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(InsightDetailViewModel.class);
        insightId = getArguments() != null ? getArguments().getString(ARG_INSIGHT_ID) : null;

        if (insightId == null) {
            showError(getString(R.string.generic_error));
            return;
        }

        binding.bookmarkButton.setOnClickListener(clicked -> viewModel.toggleBookmark());
        binding.viewArticleButton.setOnClickListener(clicked -> openFullArticle());
        binding.quizButton.setOnClickListener(clicked -> openQuiz());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getSaving().observe(getViewLifecycleOwner(), saving -> {
            boolean isSaving = Boolean.TRUE.equals(saving);
            binding.bookmarkButton.setEnabled(!isSaving);
            binding.progress.setVisibility(isSaving ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getInsight().observe(getViewLifecycleOwner(), this::renderInsight);
        viewModel.getBookmarkId().observe(getViewLifecycleOwner(), this::renderBookmark);

        viewModel.load(insightId);
    }

    /** The bookmark is a toggle icon; its icon and description show the current state. */
    private void renderBookmark(@Nullable String bookmarkId) {
        if (binding == null) {
            return;
        }
        boolean saved = bookmarkId != null && !bookmarkId.isEmpty();
        binding.bookmarkButton.setIconResource(
                saved ? R.drawable.ic_bookmark : R.drawable.ic_bookmark_outline);
        binding.bookmarkButton.setContentDescription(getString(
                saved ? R.string.remove_bookmark_action : R.string.save_bookmark_action));
    }

    /** Opens the original article/repository page in a browser when one is known. */
    private void openFullArticle() {
        String url = currentInsight != null ? currentInsight.getSourceUrl() : null;
        if (url == null || url.isEmpty()) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException error) {
            MessageDialog.show(this, getString(R.string.no_browser_error));
        }
    }

    private void openQuiz() {
        if (insightId == null) {
            return;
        }
        Bundle arguments = new Bundle();
        arguments.putString(ARG_INSIGHT_ID, insightId);
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_insightDetailFragment_to_quizFragment, arguments);
    }

    private void renderInsight(@Nullable Insight insight) {
        if (binding == null || insight == null) {
            return;
        }
        currentInsight = insight;

        binding.insightTitle.setText(insight.getTitle());
        binding.insightMeta.setText(getString(
                R.string.insight_meta,
                insight.getCategory().getName(),
                getResources().getQuantityString(
                        R.plurals.minutes_read,
                        insight.getEstimatedReadMinutes(),
                        insight.getEstimatedReadMinutes())));
        boolean quizCompleted = insight.isQuizCompleted();
        binding.insightStatus.setVisibility(quizCompleted ? View.VISIBLE : View.GONE);
        binding.quizButton.setText(quizCompleted
                ? R.string.retake_quiz_action
                : R.string.start_quiz_action);

        binding.insightIntroduction.setText(insight.getIntroduction());
        binding.insightBody.setText(valueOrEmpty(insight.getBody()));

        String sourceUrl = insight.getSourceUrl();
        binding.viewArticleButton.setVisibility(
                sourceUrl != null && !sourceUrl.isEmpty() ? View.VISIBLE : View.GONE);

        renderSection(insight.getPracticalExample(),
                binding.exampleTitle, binding.insightExample);
        renderSection(insight.getRealWorldApplication(),
                binding.applicationTitle, binding.insightApplication);
        renderSection(insight.getKeyTakeaway(),
                binding.takeawayTitle, binding.insightTakeaway);
    }

    private void renderSection(@Nullable String content, @NonNull TextView title,
                               @NonNull TextView text) {
        boolean visible = content != null && !content.trim().isEmpty();
        title.setVisibility(visible ? View.VISIBLE : View.GONE);
        text.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            text.setText(content);
        }
    }

    @NonNull
    private String valueOrEmpty(@Nullable String value) {
        return value != null ? value : "";
    }

    private void showError(@NonNull String message) {
        if (binding != null) {
            binding.errorText.setVisibility(View.VISIBLE);
            binding.errorText.setText(message);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Returning from the quiz updates the done status; the first load is
        // still in flight when currentInsight is null.
        if (insightId != null && currentInsight != null) {
            viewModel.load(insightId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
