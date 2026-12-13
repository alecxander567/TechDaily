package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.data.repository.UserRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.UserPreferences;
import com.techdaily.app.util.FormValidator;

import java.util.List;

/** Presentation state for the preferences screen. */
public class PreferencesViewModel extends ViewModel {

    private final UserRepository userRepository = AppContainer.get().userRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> message = new MutableLiveData<>(null);
    private final MutableLiveData<UserPreferences> preferences = new MutableLiveData<>(null);
    private final MutableLiveData<List<ProgrammingLanguage>> languages = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<String> getMessage() {
        return message;
    }

    @NonNull
    public LiveData<UserPreferences> getPreferences() {
        return preferences;
    }

    @NonNull
    public LiveData<List<ProgrammingLanguage>> getLanguages() {
        return languages;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        userRepository.getPreferences(result -> {
            if (result.isSuccess()) {
                preferences.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
            loadLanguages();
        });
    }

    private void loadLanguages() {
        userRepository.getLanguages(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                languages.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void save(@NonNull String experienceLevel, @NonNull String challengeDifficulty,
                     @Nullable String preferredLanguageId, @NonNull String timezone,
                     boolean reminderEnabled, @NonNull String reminderTime) {
        String validationError = FormValidator.preferences(timezone, reminderEnabled, reminderTime);
        if (validationError != null) {
            error.setValue(validationError);
            return;
        }

        ApiDtos.UpdatePreferencesRequest request = new ApiDtos.UpdatePreferencesRequest();
        request.experienceLevel = experienceLevel;
        request.challengeDifficulty = challengeDifficulty;
        request.preferredLanguageId = preferredLanguageId;
        request.timezone = timezone.trim();
        request.reminderEnabled = reminderEnabled;
        request.reminderTime = reminderTime.trim().isEmpty() ? null : reminderTime.trim();

        loading.setValue(true);
        error.setValue(null);
        message.setValue(null);
        userRepository.updatePreferences(request, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                preferences.setValue(result.getData());
                message.setValue("Preferences saved");
            } else {
                error.setValue(result.getError());
            }
        });
    }
}
