package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.QuizRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizQuestion;
import com.techdaily.app.model.QuizResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Presentation state for one quiz attempt. Selections live here so rotation
 * keeps in-progress answers; the API reuses the open attempt after process
 * death instead of creating a duplicate.
 */
public class QuizViewModel extends ViewModel {

    private final QuizRepository quizRepository = AppContainer.get().quizRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> unavailable = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<QuizAttempt> attempt = new MutableLiveData<>(null);
    private final MutableLiveData<QuizResult> result = new MutableLiveData<>(null);
    /** One-shot event for the score modal, so rotation does not re-open it. */
    private final MutableLiveData<QuizResult> scoreDialog = new MutableLiveData<>(null);
    private final Map<String, String> selections = new HashMap<>();

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<Boolean> getSubmitting() {
        return submitting;
    }

    @NonNull
    public LiveData<Boolean> getUnavailable() {
        return unavailable;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<QuizAttempt> getAttempt() {
        return attempt;
    }

    @NonNull
    public LiveData<QuizResult> getResult() {
        return result;
    }

    @NonNull
    public Map<String, String> getSelections() {
        return selections;
    }

    @NonNull
    public LiveData<QuizResult> getScoreDialog() {
        return scoreDialog;
    }

    /** Marks the score modal as shown; call after displaying it. */
    public void consumeScoreDialog() {
        scoreDialog.setValue(null);
    }

    /**
     * Loads the screen once; repeated calls (for example after rotation) are
     * no-ops. A previously submitted quiz is restored (score and answers) and
     * stays until the user presses Try again.
     */
    public void ensureStarted(@NonNull String insightId) {
        if (attempt.getValue() != null || result.getValue() != null
                || Boolean.TRUE.equals(loading.getValue())) {
            return;
        }
        loading.setValue(true);
        quizRepository.getLatestResult(insightId, previous -> {
            loading.setValue(false);
            if (previous.isSuccess() && previous.getData() != null) {
                result.setValue(previous.getData());
            } else {
                start(insightId);
            }
        });
    }

    /** Starts a fresh attempt after a submitted quiz, clearing previous answers. */
    public void restart(@NonNull String insightId) {
        selections.clear();
        attempt.setValue(null);
        result.setValue(null);
        start(insightId);
    }

    public void selectOption(@NonNull String questionId, @NonNull String optionId) {
        selections.put(questionId, optionId);
    }

    public boolean isComplete() {
        QuizAttempt current = attempt.getValue();
        if (current == null || current.getQuestions().isEmpty()) {
            return false;
        }
        for (QuizQuestion question : current.getQuestions()) {
            if (!selections.containsKey(question.getId())) {
                return false;
            }
        }
        return true;
    }

    public void submit() {
        QuizAttempt current = attempt.getValue();
        if (current == null || !isComplete() || Boolean.TRUE.equals(submitting.getValue())) {
            return;
        }

        submitting.setValue(true);
        error.setValue(null);
        quizRepository.submitAttempt(current.getId(), new HashMap<>(selections),
                repositoryResult -> {
                    submitting.setValue(false);
                    if (repositoryResult.isSuccess()) {
                        result.setValue(repositoryResult.getData());
                        scoreDialog.setValue(repositoryResult.getData());
                    } else {
                        error.setValue(repositoryResult.getError());
                    }
                });
    }

    private void start(@NonNull String insightId) {
        loading.setValue(true);
        error.setValue(null);
        unavailable.setValue(false);
        quizRepository.startAttempt(insightId, repositoryResult -> {
            loading.setValue(false);
            if (repositoryResult.isSuccess()) {
                QuizAttempt loaded = repositoryResult.getData();
                attempt.setValue(loaded);
                if (loaded != null) {
                    // Never carry answers across a different set of questions.
                    selections.keySet().retainAll(questionIds(loaded));
                }
            } else {
                // No quiz could be produced for this article; the screen offers a retry.
                unavailable.setValue(true);
            }
        });
    }

    @NonNull
    private static Set<String> questionIds(@NonNull QuizAttempt attempt) {
        Set<String> ids = new HashSet<>();
        for (QuizQuestion question : attempt.getQuestions()) {
            ids.add(question.getId());
        }
        return ids;
    }
}
