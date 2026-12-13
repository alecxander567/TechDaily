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
import com.techdaily.app.databinding.FragmentLoginBinding;
import com.techdaily.app.viewmodel.AuthViewModel;

public class LoginFragment extends Fragment {

    @Nullable
    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.loginButton.setOnClickListener(clicked -> viewModel.login(
                textOf(binding.emailInput), textOf(binding.passwordInput)));
        binding.registerLink.setOnClickListener(clicked -> NavHostFragment
                .findNavController(this)
                .navigate(R.id.action_loginFragment_to_registerFragment));

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            binding.loginButton.setEnabled(!isLoading);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.errorText.setText(message);
        });
        viewModel.getAuthenticatedUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_loginFragment_to_homeFragment);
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
        binding = null;
    }
}
