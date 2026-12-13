package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.AuthRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.User;
import com.techdaily.app.util.FormValidator;

/** Presentation state for login and registration. */
public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository = AppContainer.get().authRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<User> authenticatedUser = new MutableLiveData<>(null);

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<User> getAuthenticatedUser() {
        return authenticatedUser;
    }

    public void login(@NonNull String email, @NonNull String password) {
        String validationError = FormValidator.login(email, password);
        if (validationError != null) {
            error.setValue(validationError);
            return;
        }
        runAuthCall(callback -> authRepository.login(email.trim(), password, callback));
    }

    public void register(@NonNull String displayName, @NonNull String email,
                         @NonNull String password, @NonNull String confirmPassword) {
        String validationError =
                FormValidator.registration(displayName, email, password, confirmPassword);
        if (validationError != null) {
            error.setValue(validationError);
            return;
        }
        runAuthCall(callback -> authRepository.register(
                displayName.trim(), email.trim(), password, callback));
    }

    @Nullable
    public String getCurrentError() {
        return error.getValue();
    }

    private void runAuthCall(@NonNull AuthCall call) {
        loading.setValue(true);
        error.setValue(null);
        call.execute(result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                authenticatedUser.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    private interface AuthCall {
        void execute(@NonNull com.techdaily.app.data.repository.RepositoryCallback<User> callback);
    }
}
