package com.techdaily.app.ui.auth;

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
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.databinding.FragmentRegisterBinding;
import com.techdaily.app.viewmodel.AuthViewModel;

public class RegisterFragment extends Fragment {

    @Nullable
    private FragmentRegisterBinding binding;
    @Nullable
    private AuthBackground authBackground;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        authBackground = AuthBackground.start(binding.bgIcon1, binding.bgIcon2, binding.bgIcon3,
                binding.bgIcon4, binding.bgIcon5, binding.bgIcon6);

        binding.registerButton.setOnClickListener(clicked -> viewModel.register(
                textOf(binding.displayNameInput),
                textOf(binding.emailInput),
                textOf(binding.passwordInput),
                textOf(binding.confirmPasswordInput)));
        binding.loginLink.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigateUp());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            binding.registerButton.setEnabled(!isLoading);
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
        viewModel.getAuthenticatedUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_registerFragment_to_homeFragment);
            }
        });
    }

    @NonNull
    private static String textOf(@Nullable android.widget.EditText input) {
        return input != null && input.getText() != null ? input.getText().toString() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (authBackground != null) {
            authBackground.stop();
            authBackground = null;
        }
        binding = null;
    }
}
