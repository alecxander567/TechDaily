package com.techdaily.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {

    @Nullable
    private FragmentHomeBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.profileButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_homeFragment_to_profileFragment));
        binding.preferencesButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_homeFragment_to_preferencesFragment));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
