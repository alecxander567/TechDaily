package com.techdaily.app.ui.insights;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
import com.techdaily.app.databinding.FragmentInsightListBinding;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.InsightCategory;
import com.techdaily.app.viewmodel.InsightListViewModel;

import java.util.ArrayList;
import java.util.List;

public class InsightListFragment extends Fragment {

    private static final String ARG_INSIGHT_ID = "insightId";

    @Nullable
    private FragmentInsightListBinding binding;
    private InsightListViewModel viewModel;
    private InsightAdapter adapter;
    private AlertDialog blockingDialog;
    private final List<InsightCategory> categories = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInsightListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(InsightListViewModel.class);

        adapter = new InsightAdapter(this::openInsight);
        binding.insightList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.insightList.setAdapter(adapter);
        binding.bookmarksButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_insightListFragment_to_bookmarkListFragment));
        binding.generateButton.setOnClickListener(clicked -> viewModel.generateToday());

        binding.categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View selected, int position, long id) {
                viewModel.selectCategory(categorySlugAt(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                viewModel.selectCategory(null);
            }
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getGenerating().observe(getViewLifecycleOwner(), generating -> {
            boolean busy = Boolean.TRUE.equals(generating);
            binding.generateButton.setEnabled(!busy);
            binding.generateButton.setText(busy
                    ? R.string.generating_insight_action
                    : R.string.generate_insight_action);
            if (busy) {
                showBlockingDialog(R.string.generating_insight_action);
            } else {
                dismissBlockingDialog();
            }
        });
        viewModel.getTodayInsight().observe(getViewLifecycleOwner(), insight ->
                binding.generateButton.setVisibility(insight != null ? View.GONE : View.VISIBLE));
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getCategories().observe(getViewLifecycleOwner(), this::renderCategories);
        viewModel.getInsights().observe(getViewLifecycleOwner(), insights -> {
            adapter.submitList(insights);
            binding.emptyText.setVisibility(
                    insights == null || insights.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    private void renderCategories(@Nullable List<InsightCategory> loaded) {
        if (binding == null) {
            return;
        }
        categories.clear();
        if (loaded != null) {
            categories.addAll(loaded);
        }

        List<String> names = new ArrayList<>();
        names.add(getString(R.string.all_categories));
        for (InsightCategory category : categories) {
            names.add(category.getName());
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, names);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.categorySpinner.setAdapter(spinnerAdapter);

        String selected = viewModel.getSelectedCategorySlug();
        if (selected != null) {
            for (int index = 0; index < categories.size(); index++) {
                if (selected.equals(categories.get(index).getSlug())) {
                    binding.categorySpinner.setSelection(index + 1, false);
                    break;
                }
            }
        }
    }

    @Nullable
    private String categorySlugAt(int position) {
        int index = position - 1;
        if (index < 0 || index >= categories.size()) {
            return null;
        }
        return categories.get(index).getSlug();
    }

    private void openInsight(@NonNull Insight insight) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_INSIGHT_ID, insight.getId());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_insightListFragment_to_insightDetailFragment, arguments);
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
