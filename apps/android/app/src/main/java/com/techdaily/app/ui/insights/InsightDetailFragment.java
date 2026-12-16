package com.techdaily.app.ui.insights;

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
        viewModel.getBookmarkId().observe(getViewLifecycleOwner(), bookmarkId ->
                binding.bookmarkButton.setText(bookmarkId == null
                        ? R.string.save_bookmark_action
                        : R.string.remove_bookmark_action));

        viewModel.load(insightId);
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

    private void renderInsight(@Nullable Insight insight) {        if (binding == null || insight == null) {
            return;
        }

        binding.insightTitle.setText(insight.getTitle());
        binding.insightMeta.setText(getString(
                R.string.insight_meta,
                insight.getCategory().getName(),
                getResources().getQuantityString(
                        R.plurals.minutes_read,
                        insight.getEstimatedReadMinutes(),
                        insight.getEstimatedReadMinutes())));
        binding.insightIntroduction.setText(insight.getIntroduction());
        binding.insightBody.setText(valueOrEmpty(insight.getBody()));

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
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
