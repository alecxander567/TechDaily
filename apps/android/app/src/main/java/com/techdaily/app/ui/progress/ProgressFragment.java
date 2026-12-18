package com.techdaily.app.ui.progress;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentProgressBinding;
import com.techdaily.app.viewmodel.ProgressViewModel;

/** Full progress overview: streak, totals, summaries, and recent activity. */
public class ProgressFragment extends Fragment {

    @Nullable
    private FragmentProgressBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProgressBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProgressViewModel viewModel = new ViewModelProvider(this).get(ProgressViewModel.class);
        new ProgressSectionBinder(this, binding.progressSection, viewModel,
                R.id.action_progressFragment_to_activityHistoryFragment).bind();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
