package com.techdaily.app.ui.preferences;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.techdaily.app.data.local.ThemePreferences;
import com.techdaily.app.databinding.ViewPreferencesSectionBinding;

/**
 * Binds the device-local appearance preference shown on Profile. Account
 * settings are intentionally not part of this section.
 */
public final class PreferencesSectionBinder {

    private final Fragment fragment;
    private final ViewPreferencesSectionBinding binding;

    public PreferencesSectionBinder(@NonNull Fragment fragment,
                                    @NonNull ViewPreferencesSectionBinding binding) {
        this.fragment = fragment;
        this.binding = binding;
    }

    /** Applies the saved theme and listens for changes. Call once per view lifecycle. */
    public void bind() {
        binding.darkModeSwitch.setChecked(
                ThemePreferences.isDarkMode(fragment.requireContext()));
        binding.darkModeSwitch.setOnCheckedChangeListener((button, checked) ->
                ThemePreferences.setDarkMode(fragment.requireContext(), checked));
    }
}
