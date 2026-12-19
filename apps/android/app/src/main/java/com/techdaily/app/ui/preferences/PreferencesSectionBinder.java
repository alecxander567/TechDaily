package com.techdaily.app.ui.preferences;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ViewPreferencesSectionBinding;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.UserPreferences;
import com.techdaily.app.reminders.ReminderScheduler;
import com.techdaily.app.ui.common.MessageDialog;
import com.techdaily.app.viewmodel.PreferencesViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Binds the reusable preferences form (experience, difficulty, language,
 * timezone, reminders) so Profile can show it inline.
 */
public final class PreferencesSectionBinder {

    /** Request code handled by {@link com.techdaily.app.ui.profile.ProfileFragment}. */
    public static final int NOTIFICATION_PERMISSION_REQUEST = 1001;

    private final Fragment fragment;
    private final ViewPreferencesSectionBinding binding;
    private final PreferencesViewModel viewModel;
    private final String[] experienceValues;
    private final String[] difficultyValues;
    private final List<ProgrammingLanguage> languages = new ArrayList<>();

    @Nullable
    private UserPreferences currentPreferences;
    private boolean formReady;
    private boolean rendering;
    @Nullable
    private String lastSavedSignature;

    public PreferencesSectionBinder(@NonNull Fragment fragment,
                                    @NonNull ViewPreferencesSectionBinding binding,
                                    @NonNull PreferencesViewModel viewModel) {
        this.fragment = fragment;
        this.binding = binding;
        this.viewModel = viewModel;
        this.experienceValues = fragment.getResources()
                .getStringArray(R.array.experience_level_values);
        this.difficultyValues = fragment.getResources()
                .getStringArray(R.array.challenge_difficulty_values);
    }

    /** Observes the view model and loads the data. Call once per view lifecycle. */
    public void bind() {
        setupSpinner(binding.experienceSpinner, R.array.experience_levels);
        setupSpinner(binding.difficultySpinner, R.array.challenge_difficulties);

        binding.timezoneInput.setText(TimeZone.getDefault().getID());
        binding.reminderTimeLayout.setEnabled(binding.reminderSwitch.isChecked());

        setupAutoSaveListeners();

        viewModel.getLoading().observe(fragment.getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(fragment.getViewLifecycleOwner(),
                message -> MessageDialog.show(fragment, message));
        viewModel.getMessage().observe(fragment.getViewLifecycleOwner(), message -> {
            binding.messageText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.messageText.setText(message);
        });
        viewModel.getPreferences().observe(fragment.getViewLifecycleOwner(), preferences -> {
            if (preferences != null) {
                renderPreferences(preferences);
            }
        });
        viewModel.getLanguages().observe(fragment.getViewLifecycleOwner(), loadedLanguages -> {
            if (loadedLanguages != null) {
                languages.clear();
                languages.addAll(loadedLanguages);
                renderLanguageSpinner();
            }
        });

        viewModel.load();
    }

    private void setupSpinner(@NonNull Spinner spinner, int labelsArray) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                fragment.requireContext(), labelsArray, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    /**
     * Every control saves itself: spinners and the reminder switch immediately,
     * text fields when they lose focus or the IME is done. No save button.
     */
    private void setupAutoSaveListeners() {
        AdapterView.OnItemSelectedListener selectionListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View selected, int position, long id) {
                saveIfChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Nothing to save.
            }
        };
        binding.experienceSpinner.setOnItemSelectedListener(selectionListener);
        binding.difficultySpinner.setOnItemSelectedListener(selectionListener);
        binding.languageSpinner.setOnItemSelectedListener(selectionListener);

        binding.reminderSwitch.setOnCheckedChangeListener((button, checked) -> {
            binding.reminderTimeLayout.setEnabled(checked);
            if (checked) {
                requestNotificationPermissionIfNeeded();
            }
            saveIfChanged();
        });

        binding.timezoneInput.setOnFocusChangeListener((field, hasFocus) -> {
            if (!hasFocus) {
                saveIfChanged();
            }
        });
        binding.reminderTimeInput.setOnFocusChangeListener((field, hasFocus) -> {
            if (!hasFocus) {
                saveIfChanged();
            }
        });
        binding.timezoneInput.setOnEditorActionListener(this::onEditorAction);
        binding.reminderTimeInput.setOnEditorActionListener(this::onEditorAction);
    }

    private boolean onEditorAction(@NonNull android.widget.TextView field, int actionId,
                                   @Nullable android.view.KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_DONE) {
            saveIfChanged();
            field.clearFocus();
            return true;
        }
        return false;
    }

    /** Saves only when the form is loaded, not being rendered, and actually changed. */
    private void saveIfChanged() {
        if (!formReady || rendering) {
            return;
        }
        String signature = currentFormSignature();
        if (signature.equals(lastSavedSignature)) {
            return;
        }
        lastSavedSignature = signature;
        viewModel.save(
                selectedValue(binding.experienceSpinner.getSelectedItemPosition(), experienceValues),
                selectedValue(binding.difficultySpinner.getSelectedItemPosition(), difficultyValues),
                selectedLanguageId(),
                textOf(binding.timezoneInput),
                binding.reminderSwitch.isChecked(),
                textOf(binding.reminderTimeInput));
    }

    @NonNull
    private String currentFormSignature() {
        return selectedValue(binding.experienceSpinner.getSelectedItemPosition(), experienceValues)
                + "|" + selectedValue(binding.difficultySpinner.getSelectedItemPosition(),
                difficultyValues)
                + "|" + selectedLanguageId()
                + "|" + textOf(binding.timezoneInput).trim()
                + "|" + binding.reminderSwitch.isChecked()
                + "|" + textOf(binding.reminderTimeInput).trim();
    }

    private void renderPreferences(@NonNull UserPreferences preferences) {
        currentPreferences = preferences;
        rendering = true;
        try {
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
        } finally {
            rendering = false;
            formReady = true;
            lastSavedSignature = currentFormSignature();
        }

        // Keep the local WorkManager chain in step with the server-side setting.
        ReminderScheduler.sync(fragment.requireContext(), preferences.isReminderEnabled(),
                preferences.getReminderTime(), preferences.getTimezone());
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(fragment.requireContext(),
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fragment.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                NOTIFICATION_PERMISSION_REQUEST);
    }

    private void renderLanguageSpinner() {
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
            binding.languageSpinner.setAdapter(adapter);
            selectPreferredLanguage();
        } finally {
            rendering = false;
            if (formReady) {
                lastSavedSignature = currentFormSignature();
            }
        }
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
    private static String textOf(@Nullable EditText input) {
        return input != null && input.getText() != null ? input.getText().toString() : "";
    }
}
