package com.techdaily.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentProfileBinding;
import com.techdaily.app.viewmodel.ProfileViewModel;

public class ProfileFragment extends Fragment {

    @Nullable
    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        binding.saveButton.setOnClickListener(clicked -> {
            String displayName = binding.displayNameInput.getText() != null
                    ? binding.displayNameInput.getText().toString() : "";
            viewModel.saveDisplayName(displayName);
        });
        binding.preferencesButton.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_profileFragment_to_preferencesFragment));
        binding.signOutButton.setOnClickListener(clicked -> viewModel.signOut());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            binding.saveButton.setEnabled(!isLoading);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.errorText.setText(message);
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            binding.messageText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.messageText.setText(message);
        });
        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.emailText.setText(user.getEmail());
                binding.displayNameInput.setText(user.getDisplayName());
            }
        });
        viewModel.getSignedOut().observe(getViewLifecycleOwner(), signedOut -> {
            if (Boolean.TRUE.equals(signedOut)) {
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_profileFragment_to_loginFragment);
            }
        });

        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
