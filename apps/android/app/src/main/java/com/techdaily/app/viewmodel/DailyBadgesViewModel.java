package com.techdaily.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.techdaily.app.data.repository.ChallengeRepository;
import com.techdaily.app.data.repository.DailyContentRepository;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.DailyContent;
import com.techdaily.app.model.Insight;

/**
 * Tracks whether today's challenge and insight still need the user's attention,
 * so the footer navigation can show one dot per incomplete daily item.
 */
public class DailyBadgesViewModel extends ViewModel {

    private final DailyContentRepository dailyContentRepository =
            AppContainer.get().dailyContentRepository();
    private final ChallengeRepository challengeRepository = AppContainer.get().challengeRepository();

    private final MutableLiveData<Boolean> challengePending = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> insightPending = new MutableLiveData<>(false);

    @NonNull
    public LiveData<Boolean> getChallengePending() {
        return challengePending;
    }

    @NonNull
    public LiveData<Boolean> getInsightPending() {
        return insightPending;
    }

    /** Reloads today's content and completion state from the server. */
    public void refresh() {
        dailyContentRepository.getToday(result -> {
            DailyContent content = result.isSuccess() ? result.getData() : null;
            Challenge challenge = content != null ? content.getChallenge() : null;
            Insight insight = content != null ? content.getInsight() : null;

            insightPending.setValue(insight != null && !insight.isQuizCompleted());
            if (challenge == null) {
                challengePending.setValue(false);
            } else {
                loadChallengeStatus(challenge.getId());
            }
        });
    }

    /** Clears both dots, for example after signing out. */
    public void clear() {
        challengePending.setValue(false);
        insightPending.setValue(false);
    }

    private void loadChallengeStatus(@NonNull String challengeId) {
        challengeRepository.getAttempts(challengeId, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                return;
            }
            boolean done = false;
            for (ChallengeAttempt attempt : result.getData()) {
                if (attempt.isCompleted()) {
                    done = true;
                    break;
                }
            }
            challengePending.setValue(!done);
        });
    }
}
