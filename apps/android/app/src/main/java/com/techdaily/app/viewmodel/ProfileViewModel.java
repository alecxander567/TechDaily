package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.AuthRepository;
import com.techdaily.app.data.repository.UserRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.User;

import java.util.List;

/** Presentation state for the profile screen. */
public class ProfileViewModel extends ViewModel {

    private final UserRepository userRepository = AppContainer.get().userRepository();
    private final AuthRepository authRepository = AppContainer.get().authRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> message = new MutableLiveData<>(null);
    private final MutableLiveData<User> user = new MutableLiveData<>(null);
    private final MutableLiveData<List<ProgrammingLanguage>> languages =
            new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> signedOut = new MutableLiveData<>(false);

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
    public LiveData<User> getUser() {
        return user;
    }

    @NonNull
    public LiveData<List<ProgrammingLanguage>> getLanguages() {
        return languages;
    }

    @NonNull
    public LiveData<Boolean> getSignedOut() {
        return signedOut;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
        userRepository.getMe(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                user.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void saveDisplayName(@NonNull String displayName) {
        if (displayName.trim().isEmpty()) {
            error.setValue("Display name is required");
            return;
        }
        loading.setValue(true);
        error.setValue(null);
        message.setValue(null);
        userRepository.updateDisplayName(displayName.trim(), result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                user.setValue(result.getData());
                message.setValue("Profile updated");
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void loadLanguages() {
        userRepository.getLanguages(result -> {
            if (result.isSuccess()) {
                languages.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    /** Saves the preferred programming language; null clears it. */
    public void savePreferredLanguage(@Nullable String languageId) {
        loading.setValue(true);
        error.setValue(null);
        message.setValue(null);
        userRepository.updatePreferredLanguage(languageId, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                user.setValue(result.getData());
                message.setValue("Programming language updated");
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void signOut() {
        authRepository.logout(result -> signedOut.setValue(true));
    }
}
