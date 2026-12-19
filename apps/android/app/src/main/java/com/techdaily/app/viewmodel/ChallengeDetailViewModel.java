package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.data.repository.UserRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.ChallengeLanguageVersion;
import com.techdaily.app.model.CodeExecution;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Presentation state for the challenge detail screen and manual editor. */
public class ChallengeDetailViewModel extends ViewModel {

    private final ChallengeRepository challengeRepository =
            AppContainer.get().challengeRepository();
    private final UserRepository userRepository = AppContainer.get().userRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> autoReviewing = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> running = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<Challenge> challenge = new MutableLiveData<>(null);
    private final MutableLiveData<String> selectedLanguageId = new MutableLiveData<>(null);
    private final MutableLiveData<List<ChallengeHint>> revealedHints = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> remainingHints = new MutableLiveData<>(0);
    private final MutableLiveData<String> referenceSolution = new MutableLiveData<>(null);
    private final MutableLiveData<List<ChallengeAttempt>> attempts = new MutableLiveData<>(null);
    private final MutableLiveData<CodeExecution> executionResult = new MutableLiveData<>(null);

    private final List<ChallengeHint> allHints = new ArrayList<>();
    /** Last text the AI reviewed, per language, so an unchanged editor is not re-reviewed. */
    private final Map<String, String> lastReviewedText = new HashMap<>();
    @Nullable
    private String preferredLanguageId;

    @Nullable
    private String pendingReviewText;
    @Nullable
    private String pendingChallengeId;
    @Nullable
    private String pendingLanguageId;
    private boolean reviewInFlight;
    private int reviewRequestId;

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<Boolean> getSaving() {
        return saving;
    }

    /** True while an automatic AI review of the edited solution is in flight. */
    @NonNull
    public LiveData<Boolean> getAutoReviewing() {
        return autoReviewing;
    }

    @NonNull
    public LiveData<String> getError() {
        return error;
    }

    @NonNull
    public LiveData<Challenge> getChallenge() {
        return challenge;
    }

    /**
     * Language used by the editor: the user's preferred language when the
     * challenge has a version for it, otherwise the first available version.
     */
    @NonNull
    public LiveData<String> getSelectedLanguageId() {
        return selectedLanguageId;
    }

    @NonNull
    public LiveData<List<ChallengeHint>> getRevealedHints() {
        return revealedHints;
    }

    @NonNull
    public LiveData<Integer> getRemainingHints() {
        return remainingHints;
    }

    @NonNull
    public LiveData<String> getReferenceSolution() {
        return referenceSolution;
    }

    @NonNull
    public LiveData<List<ChallengeAttempt>> getAttempts() {
        return attempts;
    }

    /** True while the sandbox is running the solution. */
    @NonNull
    public LiveData<Boolean> getRunning() {
        return running;
    }

    @NonNull
    public LiveData<CodeExecution> getExecutionResult() {
        return executionResult;
    }

    /** One-shot event: the fragment renders the output once and consumes it. */
    public void consumeExecution() {
        executionResult.setValue(null);
    }

    public void load(@NonNull String challengeId) {
        loading.setValue(true);
        error.setValue(null);
        referenceSolution.setValue(null);
        allHints.clear();
        revealedHints.setValue(new ArrayList<>());
        remainingHints.setValue(0);

        challengeRepository.getChallenge(challengeId, result -> {
            if (result.isSuccess()) {
                challenge.setValue(result.getData());
                resolveSelectedLanguage();
            } else {
                error.setValue(result.getError());
            }
        });
        // The preferred language decides which challenge version is edited.
        userRepository.getPreferences(result -> {
            if (result.isSuccess() && result.getData() != null) {
                preferredLanguageId = result.getData().getPreferredLanguageId();
                resolveSelectedLanguage();
            }
        });
        challengeRepository.getHints(challengeId, result -> {
            if (result.isSuccess() && result.getData() != null) {
                allHints.addAll(result.getData());
                remainingHints.setValue(allHints.size());
            } else if (!result.isSuccess()) {
                error.setValue(result.getError());
            }
        });
        challengeRepository.getAttempts(challengeId, result -> {
            loading.setValue(false);
            if (result.isSuccess()) {
                attempts.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    public void revealNextHint() {
        List<ChallengeHint> shown = revealedHints.getValue() != null
                ? new ArrayList<>(revealedHints.getValue())
                : new ArrayList<>();
        if (shown.size() >= allHints.size()) {
            return;
        }
        shown.add(allHints.get(shown.size()));
        revealedHints.setValue(shown);
        remainingHints.setValue(allHints.size() - shown.size());
    }

    public void revealSolution(@NonNull String challengeId, @Nullable String languageId) {
        error.setValue(null);
        challengeRepository.getReferenceSolution(challengeId, languageId, result -> {
            if (result.isSuccess()) {
                referenceSolution.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    /**
     * Explicit submit: saves the typed solution and marks the attempt complete.
     * The AI review runs automatically as the solution changes, so it is not
     * repeated here; pending review work is superseded by this action.
     */
    public void markComplete(@NonNull String challengeId, @Nullable String languageId,
                             @NonNull String solutionText) {
        if (languageId == null) {
            error.setValue("Choose a language first");
            return;
        }
        if (solutionText.trim().isEmpty()) {
            error.setValue("Write a solution before marking it complete");
            return;
        }

        // Ignore results from an auto review that was started for older text.
        reviewRequestId++;
        pendingReviewText = null;
        pendingChallengeId = null;
        pendingLanguageId = null;

        saving.setValue(true);
        error.setValue(null);

        challengeRepository.saveAttempt(challengeId, languageId, solutionText, saved -> {
            if (!saved.isSuccess()) {
                saving.setValue(false);
                error.setValue(saved.getError());
                return;
            }

            upsertAttempt(saved.getData());
            challengeRepository.completeChallenge(challengeId, languageId, completed -> {
                saving.setValue(false);
                if (completed.isSuccess()) {
                    upsertAttempt(completed.getData());
                } else {
                    error.setValue(completed.getError());
                }
            });
        });
    }

    /**
     * Debounced auto-review: saves the draft and asks the AI to review it, then
     * updates the attempt (and therefore the AI review container). One review
     * runs at a time; the newest text is queued behind it.
     */
    public void autoReview(@NonNull String challengeId, @Nullable String languageId,
                           @NonNull String solutionText) {
        if (languageId == null || solutionText.trim().isEmpty()
                || solutionText.equals(lastReviewedText.get(languageId))) {
            return;
        }

        if (reviewInFlight) {
            pendingReviewText = solutionText;
            pendingChallengeId = challengeId;
            pendingLanguageId = languageId;
            return;
        }
        startAutoReview(challengeId, languageId, solutionText);
    }

    private void startAutoReview(@NonNull String challengeId, @NonNull String languageId,
                                 @NonNull String solutionText) {
        reviewInFlight = true;
        int requestId = ++reviewRequestId;
        autoReviewing.setValue(true);

        challengeRepository.saveAttempt(challengeId, languageId, solutionText, saved -> {
            if (requestId != reviewRequestId) {
                finishAutoReview();
                return;
            }
            if (!saved.isSuccess()) {
                finishAutoReview();
                return;
            }

            upsertAttempt(saved.getData());
            challengeRepository.reviewAttempt(challengeId, languageId, review -> {
                if (requestId == reviewRequestId && review.isSuccess()) {
                    lastReviewedText.put(languageId, solutionText);
                    upsertAttempt(review.getData());
                }
                finishAutoReview();
            });
        });
    }

    /** Starts the queued review, if the text changed while one was running. */
    private void finishAutoReview() {
        reviewInFlight = false;
        autoReviewing.setValue(false);

        String nextText = pendingReviewText;
        String nextChallenge = pendingChallengeId;
        String nextLanguage = pendingLanguageId;
        pendingReviewText = null;
        pendingChallengeId = null;
        pendingLanguageId = null;

        if (nextText != null && nextChallenge != null && nextLanguage != null
                && !nextText.trim().isEmpty()
                && !nextText.equals(lastReviewedText.get(nextLanguage))) {
            startAutoReview(nextChallenge, nextLanguage, nextText);
        }
    }

    public void runCode(@Nullable String languageId, @NonNull String code) {
        if (languageId == null) {
            error.setValue("Choose a language first");
            return;
        }
        if (code.trim().isEmpty()) {
            error.setValue("Write a solution before running it");
            return;
        }

        running.setValue(true);
        error.setValue(null);
        executionResult.setValue(null);
        challengeRepository.executeCode(languageId, code, result -> {
            running.setValue(false);
            if (result.isSuccess()) {
                executionResult.setValue(result.getData());
            } else {
                error.setValue(result.getError());
            }
        });
    }

    @Nullable
    public ChallengeAttempt attemptForLanguage(@Nullable String languageId) {
        List<ChallengeAttempt> current = attempts.getValue();
        if (current == null || languageId == null) {
            return null;
        }
        for (ChallengeAttempt attempt : current) {
            if (languageId.equals(attempt.getLanguage().getId())) {
                return attempt;
            }
        }
        return null;
    }

    private void resolveSelectedLanguage() {
        Challenge current = challenge.getValue();
        if (current == null) {
            return;
        }
        List<ChallengeLanguageVersion> versions = current.getLanguageVersions();
        if (versions.isEmpty()) {
            selectedLanguageId.setValue(null);
            return;
        }
        if (preferredLanguageId != null) {
            for (ChallengeLanguageVersion version : versions) {
                if (preferredLanguageId.equals(version.getLanguage().getId())) {
                    selectedLanguageId.setValue(preferredLanguageId);
                    return;
                }
            }
        }
        selectedLanguageId.setValue(versions.get(0).getLanguage().getId());
    }

    private void upsertAttempt(@Nullable ChallengeAttempt attempt) {
        if (attempt == null) {
            return;
        }
        // A verdict always belongs to the saved text (the API clears it when the
        // text changes), so this also covers attempts loaded from the server.
        if (attempt.hasReview()) {
            lastReviewedText.put(attempt.getLanguage().getId(), attempt.getSolutionText());
        }
        List<ChallengeAttempt> current = attempts.getValue() != null
                ? new ArrayList<>(attempts.getValue())
                : new ArrayList<>();
        boolean replaced = false;
        for (int index = 0; index < current.size(); index++) {
            if (current.get(index).getLanguage().getId().equals(attempt.getLanguage().getId())) {
                current.set(index, attempt);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            current.add(attempt);
        }
        attempts.setValue(current);
    }
}
