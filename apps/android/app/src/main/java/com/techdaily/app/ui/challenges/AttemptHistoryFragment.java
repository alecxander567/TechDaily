package com.techdaily.app.ui.challenges;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.databinding.FragmentAttemptHistoryBinding;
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
        adapter = new AttemptAdapter();
        binding.attemptList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.attemptList.setAdapter(adapter);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.errorText.setText(message);
        });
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
