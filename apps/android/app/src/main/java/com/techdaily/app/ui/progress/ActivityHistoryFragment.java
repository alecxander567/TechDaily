package com.techdaily.app.ui.progress;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.databinding.FragmentActivityHistoryBinding;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.viewmodel.ActivityHistoryViewModel;

/** Full paginated history of completed challenges and quizzes. */
public class ActivityHistoryFragment extends Fragment {

    @Nullable
    private FragmentActivityHistoryBinding binding;
    private ActivityHistoryViewModel viewModel;
    private ActivityAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentActivityHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ActivityHistoryViewModel.class);
        adapter = new ActivityAdapter();
        binding.activityList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.activityList.setAdapter(adapter);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getActivities().observe(getViewLifecycleOwner(), activities -> {
            adapter.submitList(activities);
            binding.emptyText.setVisibility(
                    activities == null || activities.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
