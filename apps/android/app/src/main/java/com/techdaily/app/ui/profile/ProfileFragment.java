package com.techdaily.app.ui.profile;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.R;
import com.techdaily.app.reminders.ReminderScheduler;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.ui.preferences.PreferencesSectionBinder;
import com.techdaily.app.ui.progress.ProgressSectionBinder;
import com.techdaily.app.databinding.FragmentProfileBinding;
import com.techdaily.app.viewmodel.PreferencesViewModel;
import com.techdaily.app.viewmodel.ProfileViewModel;
import com.techdaily.app.viewmodel.ProgressViewModel;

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

        // The display name saves itself when the field loses focus or the IME is done.
        binding.displayNameInput.setOnFocusChangeListener((field, hasFocus) -> {
            if (!hasFocus) {
                saveDisplayName();
            }
        });
        binding.displayNameInput.setOnEditorActionListener((field, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveDisplayName();
                field.clearFocus();
                return true;
            }
            return false;
        });
        binding.signOutButton.setOnClickListener(clicked -> viewModel.signOut());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(),
                message -> MessageDialog.show(this, message));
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
                ReminderScheduler.clear(requireContext());
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_profileFragment_to_loginFragment);
            }
        });

        viewModel.load();

        // The learning progress section is shown inline instead of behind a button.
        ProgressViewModel progressViewModel =
                new ViewModelProvider(this).get(ProgressViewModel.class);
        new ProgressSectionBinder(this, binding.progressSection, progressViewModel,
                R.id.action_profileFragment_to_activityHistoryFragment).bind();

        // Preferences are edited inline too, so no separate screen is needed.
        PreferencesViewModel preferencesViewModel =
                new ViewModelProvider(this).get(PreferencesViewModel.class);
        new PreferencesSectionBinder(this, binding.preferencesSection, preferencesViewModel).bind();
    }

    private void saveDisplayName() {
        if (binding == null) {
            return;
        }
        String displayName = binding.displayNameInput.getText() != null
                ? binding.displayNameInput.getText().toString() : "";
        viewModel.saveDisplayName(displayName);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PreferencesSectionBinder.NOTIFICATION_PERMISSION_REQUEST
                && (grantResults.length == 0
                || grantResults[0] != PackageManager.PERMISSION_GRANTED)) {
            Toast.makeText(requireContext(), R.string.reminder_permission_denied,
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
