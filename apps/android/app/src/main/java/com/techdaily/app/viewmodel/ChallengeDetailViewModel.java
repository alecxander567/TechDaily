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

import java.util.ArrayList;
import java.util.List;

/** Presentation state for the challenge detail screen and manual editor. */
public class ChallengeDetailViewModel extends ViewModel {

    private final ChallengeRepository challengeRepository =
            AppContainer.get().challengeRepository();
    private final UserRepository userRepository = AppContainer.get().userRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> message = new MutableLiveData<>(null);
    private final MutableLiveData<Challenge> challenge = new MutableLiveData<>(null);
    private final MutableLiveData<String> selectedLanguageId = new MutableLiveData<>(null);
    private final MutableLiveData<List<ChallengeHint>> revealedHints = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> remainingHints = new MutableLiveData<>(0);
    private final MutableLiveData<String> referenceSolution = new MutableLiveData<>(null);
    private final MutableLiveData<List<ChallengeAttempt>> attempts = new MutableLiveData<>(null);
    private final MutableLiveData<ChallengeAttempt> reviewResult = new MutableLiveData<>(null);

    private final List<ChallengeHint> allHints = new ArrayList<>();
    @Nullable
    private String preferredLanguageId;

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<Boolean> getSaving() {
        return saving;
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

    @NonNull
    public LiveData<ChallengeAttempt> getReviewResult() {
        return reviewResult;
    }

    /** One-shot event: the fragment shows the verdict once and consumes it. */
    public void consumeReview() {
        reviewResult.setValue(null);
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

    public void saveAttempt(@NonNull String challengeId, @Nullable String languageId,
                            @NonNull String solutionText) {
        if (languageId == null) {
            error.setValue("Choose a language first");
            return;
        }
        if (solutionText.trim().isEmpty()) {
            error.setValue("Write a solution before saving");
            return;
        }

        saving.setValue(true);
        error.setValue(null);
        message.setValue(null);
        reviewResult.setValue(null);
        challengeRepository.saveAttempt(challengeId, languageId, solutionText, result -> {
            if (!result.isSuccess()) {
                saving.setValue(false);
                error.setValue(result.getError());
                return;
            }

            upsertAttempt(result.getData());
            // Check the saved solution immediately so the user gets a verdict modal.
            challengeRepository.reviewAttempt(challengeId, languageId, review -> {
                saving.setValue(false);
                if (review.isSuccess()) {
                    upsertAttempt(review.getData());
                    reviewResult.setValue(review.getData());
                } else {
                    error.setValue(review.getError());
                }
            });
        });
    }

    public void completeChallenge(@NonNull String challengeId, @Nullable String languageId) {
        if (languageId == null) {
            error.setValue("Choose a language first");
            return;
        }

        saving.setValue(true);
        error.setValue(null);
        message.setValue(null);
        challengeRepository.completeChallenge(challengeId, languageId, result -> {
            saving.setValue(false);
            if (result.isSuccess()) {
                upsertAttempt(result.getData());
                message.setValue("Challenge marked complete");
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
