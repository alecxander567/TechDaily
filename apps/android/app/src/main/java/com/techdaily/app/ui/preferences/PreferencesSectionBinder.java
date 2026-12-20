package com.techdaily.app.ui.preferences;

import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.techdaily.app.R;
import com.techdaily.app.data.local.ThemePreferences;
import com.techdaily.app.databinding.ViewPreferencesSectionBinding;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.viewmodel.ProfileViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Binds the preferences section: the preferred programming language (synced to
 * the account) and the device-local appearance toggle.
 */
public final class PreferencesSectionBinder {

    private final Fragment fragment;
    private final ViewPreferencesSectionBinding binding;
    private final ProfileViewModel viewModel;
    private final List<ProgrammingLanguage> languages = new ArrayList<>();

    @Nullable
    private String preferredLanguageId;
    /** What the spinner was last rendered with, so re-renders never save. */
    @Nullable
    private String renderedLanguageId;
    private boolean rendering;

    public PreferencesSectionBinder(@NonNull Fragment fragment,
                                    @NonNull ViewPreferencesSectionBinding binding,
                                    @NonNull ProfileViewModel viewModel) {
        this.fragment = fragment;
        this.binding = binding;
        this.viewModel = viewModel;
    }

    /** Observes the view model and loads the language catalog. Call once per view lifecycle. */
    public void bind() {
        binding.programmingLanguageSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View selected, int position,
                                               long id) {
                        String languageId = selectedLanguageId();
                        if (!rendering && !Objects.equals(languageId, renderedLanguageId)) {
                            renderedLanguageId = languageId;
                            viewModel.savePreferredLanguage(languageId);
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        // Nothing to save.
                    }
                });

        viewModel.getLanguages().observe(fragment.getViewLifecycleOwner(), loaded -> {
            if (loaded != null) {
                languages.clear();
                languages.addAll(loaded);
                renderLanguages();
            }
        });
        viewModel.getUser().observe(fragment.getViewLifecycleOwner(), user -> {
            if (user != null) {
                preferredLanguageId = user.getPreferredLanguageId();
                renderLanguages();
            }
        });

        // Appearance is device-local and applies immediately.
        binding.darkModeSwitch.setChecked(
                ThemePreferences.isDarkMode(fragment.requireContext()));
        binding.darkModeSwitch.setOnCheckedChangeListener((button, checked) ->
                ThemePreferences.setDarkMode(fragment.requireContext(), checked));

        viewModel.loadLanguages();
    }

    private void renderLanguages() {
        List<String> names = new ArrayList<>();
        names.add(fragment.getString(R.string.no_language));
        for (ProgrammingLanguage language : languages) {
            names.add(language.getName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                fragment.requireContext(), android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        rendering = true;
        try {
            binding.programmingLanguageSpinner.setAdapter(adapter);
            int selection = 0;
            if (preferredLanguageId != null) {
                for (int index = 0; index < languages.size(); index++) {
                    if (languages.get(index).getId().equals(preferredLanguageId)) {
                        selection = index + 1;
                        break;
                    }
                }
            }
            binding.programmingLanguageSpinner.setSelection(selection);
            renderedLanguageId = selection == 0 ? null : languages.get(selection - 1).getId();
        } finally {
            rendering = false;
        }
    }

    @Nullable
    private String selectedLanguageId() {
        int position = binding.programmingLanguageSpinner.getSelectedItemPosition();
        if (position <= 0 || position - 1 >= languages.size()) {
            return null;
        }
        return languages.get(position - 1).getId();
    }
}
