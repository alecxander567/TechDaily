package com.techdaily.app.ui.preferences;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentPreferencesBinding;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.UserPreferences;
import com.techdaily.app.viewmodel.PreferencesViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public class PreferencesFragment extends Fragment {

    @Nullable
    private FragmentPreferencesBinding binding;
    private PreferencesViewModel viewModel;

    private String[] experienceValues = new String[0];
    private String[] difficultyValues = new String[0];
    private final List<ProgrammingLanguage> languages = new ArrayList<>();

    @Nullable
    private UserPreferences currentPreferences;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPreferencesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PreferencesViewModel.class);

        experienceValues = getResources().getStringArray(R.array.experience_level_values);
        difficultyValues = getResources().getStringArray(R.array.challenge_difficulty_values);

        setupSpinner(binding.experienceSpinner, R.array.experience_levels);
        setupSpinner(binding.difficultySpinner, R.array.challenge_difficulties);

        binding.timezoneInput.setText(TimeZone.getDefault().getID());
        binding.reminderTimeLayout.setEnabled(binding.reminderSwitch.isChecked());
        binding.reminderSwitch.setOnCheckedChangeListener((button, checked) ->
                binding.reminderTimeLayout.setEnabled(checked));

        binding.saveButton.setOnClickListener(clicked -> viewModel.save(
                selectedValue(binding.experienceSpinner.getSelectedItemPosition(), experienceValues),
                selectedValue(binding.difficultySpinner.getSelectedItemPosition(), difficultyValues),
                selectedLanguageId(),
                textOf(binding.timezoneInput),
                binding.reminderSwitch.isChecked(),
                textOf(binding.reminderTimeInput)));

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
        viewModel.getPreferences().observe(getViewLifecycleOwner(), preferences -> {
            if (preferences != null) {
                renderPreferences(preferences);
            }
        });
        viewModel.getLanguages().observe(getViewLifecycleOwner(), loadedLanguages -> {
            if (loadedLanguages != null) {
                languages.clear();
                languages.addAll(loadedLanguages);
                renderLanguageSpinner();
            }
        });

        viewModel.load();
    }

    private void setupSpinner(@NonNull android.widget.Spinner spinner, int labelsArray) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(), labelsArray, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void renderPreferences(@NonNull UserPreferences preferences) {
        currentPreferences = preferences;
        binding.experienceSpinner.setSelection(
                indexOf(experienceValues, preferences.getExperienceLevel()));
        binding.difficultySpinner.setSelection(
                indexOf(difficultyValues, preferences.getChallengeDifficulty()));
        binding.timezoneInput.setText(preferences.getTimezone());
        binding.reminderSwitch.setChecked(preferences.isReminderEnabled());
        binding.reminderTimeLayout.setEnabled(preferences.isReminderEnabled());
        binding.reminderTimeInput.setText(preferences.getReminderTime() != null
                ? preferences.getReminderTime() : "");
        selectPreferredLanguage();
    }

    private void renderLanguageSpinner() {
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.no_language));
        for (ProgrammingLanguage language : languages) {
            names.add(language.getName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.languageSpinner.setAdapter(adapter);
        selectPreferredLanguage();
    }

    private void selectPreferredLanguage() {
        if (currentPreferences == null || currentPreferences.getPreferredLanguageId() == null) {
            return;
        }
        for (int index = 0; index < languages.size(); index++) {
            if (languages.get(index).getId().equals(currentPreferences.getPreferredLanguageId())) {
                binding.languageSpinner.setSelection(index + 1);
                return;
            }
        }
    }

    @Nullable
    private String selectedLanguageId() {
        int position = binding.languageSpinner.getSelectedItemPosition();
        if (position <= 0 || position - 1 >= languages.size()) {
            return null;
        }
        return languages.get(position - 1).getId();
    }

    private static int indexOf(@NonNull String[] values, @Nullable String value) {
        if (value != null) {
            for (int index = 0; index < values.length; index++) {
                if (values[index].equals(value)) {
                    return index;
                }
            }
        }
        return 0;
    }

    @NonNull
    private static String selectedValue(int position, @NonNull String[] values) {
        if (position < 0 || position >= values.length) {
            return values.length > 0 ? values[0] : "";
        }
        return values[position];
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
