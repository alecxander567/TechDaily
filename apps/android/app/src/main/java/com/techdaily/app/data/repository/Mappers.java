package com.techdaily.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.model.ActivityEntry;
import com.techdaily.app.model.Bookmark;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.CodeExecution;
import com.techdaily.app.model.ChallengeHint;
import com.techdaily.app.model.ChallengeLanguageVersion;
import com.techdaily.app.model.DailyContent;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.InsightCategory;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.ProgrammingLanguage;
import com.techdaily.app.model.ProgressOverview;
import com.techdaily.app.model.ProgressPeriod;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizOption;
import com.techdaily.app.model.QuizQuestion;
import com.techdaily.app.model.QuizQuestionResult;
import com.techdaily.app.model.QuizResult;
import com.techdaily.app.model.Streak;
import com.techdaily.app.model.User;
import com.techdaily.app.model.UserPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Maps API DTOs to domain models, tolerating missing fields from the server. */
final class Mappers {

    private static final String UNKNOWN = "Unknown";
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");

    private Mappers() {
    }

    @NonNull
    static User toUser(@Nullable ApiDtos.User dto) {
        if (dto == null) {
            return new User("", "", UNKNOWN, "USER");
        }
        return new User(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.email),
                dto.displayName != null ? dto.displayName : UNKNOWN,
                dto.role != null ? dto.role : "USER");
    }

    @NonNull
    static UserPreferences toPreferences(@Nullable ApiDtos.Preferences dto) {
        if (dto == null) {
            return new UserPreferences("BEGINNER", null, null, "EASY", false, null, "UTC");
        }
        return new UserPreferences(
                dto.experienceLevel != null ? dto.experienceLevel : "BEGINNER",
                dto.preferredLanguageId,
                dto.preferredLanguage != null ? dto.preferredLanguage.name : null,
                dto.challengeDifficulty != null ? dto.challengeDifficulty : "EASY",
                dto.reminderEnabled,
                dto.reminderTime,
                dto.timezone != null ? dto.timezone : "UTC");
    }

    @NonNull
    static ProgrammingLanguage toLanguage(@Nullable ApiDtos.Language dto) {
        if (dto == null) {
            return new ProgrammingLanguage("", UNKNOWN, "");
        }
        return new ProgrammingLanguage(
                valueOrEmpty(dto.id),
                dto.name != null ? dto.name : UNKNOWN,
                valueOrEmpty(dto.slug));
    }

    @NonNull
    static List<ApiDtos.Language> safeLanguages(@Nullable List<ApiDtos.Language> languages) {
        return languages != null ? languages : Collections.emptyList();
    }

    @NonNull
    static Challenge toChallenge(@Nullable ApiDtos.Challenge dto) {
        if (dto == null) {
            return new Challenge("", UNKNOWN, "", "EASY", "", null, null, null, 0, null);
        }
        List<ChallengeLanguageVersion> versions = new ArrayList<>();
        for (ApiDtos.ChallengeLanguageVersion version : safeVersions(dto.languageVersions)) {
            if (version != null) {
                versions.add(new ChallengeLanguageVersion(
                        toLanguage(version.language),
                        valueOrEmpty(version.starterCode)));
            }
        }
        return new Challenge(
                valueOrEmpty(dto.id),
                dto.title != null ? dto.title : UNKNOWN,
                valueOrEmpty(dto.description),
                dto.difficulty != null ? dto.difficulty : "EASY",
                valueOrEmpty(dto.category),
                dto.publishedAt,
                dto.requirements,
                dto.examples,
                dto.hintsCount != null ? dto.hintsCount : 0,
                versions);
    }

    @NonNull
    static ChallengeHint toHint(@Nullable ApiDtos.Hint dto) {
        if (dto == null) {
            return new ChallengeHint("", "", 0);
        }
        return new ChallengeHint(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.content),
                dto.sortOrder != null ? dto.sortOrder : 0);
    }

    @NonNull
    static ChallengeAttempt toAttempt(@Nullable ApiDtos.Attempt dto) {
        if (dto == null) {
            return new ChallengeAttempt("", "", UNKNOWN, "EASY",
                    new ProgrammingLanguage("", UNKNOWN, ""), "", ChallengeAttempt.STATUS_IN_PROGRESS,
                    null, null, null, null, null);
        }
        ApiDtos.ChallengeSummary summary = dto.challenge;
        return new ChallengeAttempt(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.challengeId),
                summary != null && summary.title != null ? summary.title : UNKNOWN,
                summary != null && summary.difficulty != null ? summary.difficulty : "EASY",
                toLanguage(dto.language),
                valueOrEmpty(dto.solutionText),
                dto.status != null ? dto.status : ChallengeAttempt.STATUS_IN_PROGRESS,
                dto.completedAt,
                dto.updatedAt,
                dto.verdict,
                dto.reviewFeedback,
                dto.reviewedAt);
    }

    @NonNull
    static List<Challenge> toChallenges(@Nullable List<ApiDtos.Challenge> challenges) {
        List<Challenge> result = new ArrayList<>();
        if (challenges != null) {
            for (ApiDtos.Challenge challenge : challenges) {
                result.add(toChallenge(challenge));
            }
        }
        return result;
    }

    @NonNull
    static List<ChallengeHint> toHints(@Nullable List<ApiDtos.Hint> hints) {
        List<ChallengeHint> result = new ArrayList<>();
        if (hints != null) {
            for (ApiDtos.Hint hint : hints) {
                result.add(toHint(hint));
            }
        }
        return result;
    }

    @NonNull
    static List<ChallengeAttempt> toAttempts(@Nullable List<ApiDtos.Attempt> attempts) {
        List<ChallengeAttempt> result = new ArrayList<>();
        if (attempts != null) {
            for (ApiDtos.Attempt attempt : attempts) {
                result.add(toAttempt(attempt));
            }
        }
        return result;
    }

    @NonNull
    static CodeExecution toCodeExecution(@Nullable ApiDtos.CodeExecution dto) {
        if (dto == null) {
            return new CodeExecution("", "", "", "", null, null, false);
        }
        return new CodeExecution(
                valueOrEmpty(dto.language),
                valueOrEmpty(dto.stdout),
                valueOrEmpty(dto.stderr),
                valueOrEmpty(dto.compileOutput),
                dto.exitCode,
                dto.status,
                Boolean.TRUE.equals(dto.timedOut));
    }

    @NonNull
    static DailyContent toDailyContent(@Nullable ApiDtos.DailyContent dto) {
        if (dto == null) {
            return new DailyContent("", "", null, null);
        }
        return new DailyContent(
                valueOrEmpty(dto.date),
                valueOrEmpty(dto.timezonePolicy),
                dto.challenge != null ? toChallenge(dto.challenge) : null,
                dto.insight != null ? toInsight(dto.insight) : null);
    }

    @NonNull
    static InsightCategory toInsightCategory(@Nullable ApiDtos.InsightCategory dto) {
        if (dto == null) {
            return new InsightCategory("", UNKNOWN, "", 0);
        }
        return new InsightCategory(
                valueOrEmpty(dto.id),
                dto.name != null ? dto.name : UNKNOWN,
                valueOrEmpty(dto.slug),
                dto.insightsCount != null ? dto.insightsCount : 0);
    }

    @NonNull
    static Insight toInsight(@Nullable ApiDtos.Insight dto) {
        if (dto == null) {
            return new Insight("", UNKNOWN, toInsightCategory(null), "",
                    null, null, null, null, 0, null, null, null);
        }
        return new Insight(
                valueOrEmpty(dto.id),
                dto.title != null ? dto.title : UNKNOWN,
                toInsightCategory(dto.category),
                valueOrEmpty(dto.introduction),
                dto.body,
                dto.practicalExample,
                dto.realWorldApplication,
                dto.keyTakeaway,
                dto.estimatedReadMinutes != null ? dto.estimatedReadMinutes : 0,
                dto.publishedAt,
                dto.bookmarkId,
                dto.sourceUrl != null ? dto.sourceUrl : firstUrl(dto.realWorldApplication));
    }

    @NonNull
    static List<Insight> toInsights(@Nullable List<ApiDtos.Insight> insights) {
        List<Insight> result = new ArrayList<>();
        if (insights != null) {
            for (ApiDtos.Insight insight : insights) {
                result.add(toInsight(insight));
            }
        }
        return result;
    }

    @NonNull
    static List<InsightCategory> toCategories(
            @Nullable List<ApiDtos.InsightCategory> categories) {
        List<InsightCategory> result = new ArrayList<>();
        if (categories != null) {
            for (ApiDtos.InsightCategory category : categories) {
                result.add(toInsightCategory(category));
            }
        }
        return result;
    }

    @NonNull
    static Bookmark toBookmark(@Nullable ApiDtos.Bookmark dto) {
        if (dto == null) {
            return new Bookmark("", Bookmark.TARGET_INSIGHT, "", null, toInsight(null));
        }
        return new Bookmark(
                valueOrEmpty(dto.id),
                dto.targetType != null ? dto.targetType : Bookmark.TARGET_INSIGHT,
                valueOrEmpty(dto.targetId),
                dto.createdAt,
                toInsight(dto.insight));
    }

    @NonNull
    static List<Bookmark> toBookmarks(@Nullable List<ApiDtos.Bookmark> bookmarks) {
        List<Bookmark> result = new ArrayList<>();
        if (bookmarks != null) {
            for (ApiDtos.Bookmark bookmark : bookmarks) {
                result.add(toBookmark(bookmark));
            }
        }
        return result;
    }

    @NonNull
    static NewsItem toNewsItem(@Nullable ApiDtos.NewsItem dto) {
        if (dto == null) {
            return new NewsItem("", 0, 0, UNKNOWN, null, null, UNKNOWN, 0, 0, null, null);
        }
        return new NewsItem(
                valueOrEmpty(dto.id),
                dto.hnId != null ? dto.hnId : 0,
                dto.rank != null ? dto.rank : 0,
                dto.title != null ? dto.title : UNKNOWN,
                dto.url,
                dto.imageUrl,
                dto.author != null ? dto.author : UNKNOWN,
                dto.score != null ? dto.score : 0,
                dto.commentsCount != null ? dto.commentsCount : 0,
                dto.storyTime,
                dto.discussionUrl);
    }

    @NonNull
    static List<NewsItem> toNewsItems(@Nullable List<ApiDtos.NewsItem> items) {
        List<NewsItem> result = new ArrayList<>();
        if (items != null) {
            for (ApiDtos.NewsItem item : items) {
                result.add(toNewsItem(item));
            }
        }
        return result;
    }

    @NonNull
    static QuizAttempt toQuizAttempt(@Nullable ApiDtos.QuizAttempt dto) {
        if (dto == null) {
            return new QuizAttempt("", "", 0, 0, null, null, Collections.emptyList());
        }
        return new QuizAttempt(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.insightId),
                dto.score != null ? dto.score : 0,
                dto.totalQuestions != null ? dto.totalQuestions : 0,
                dto.startedAt,
                dto.submittedAt,
                toQuizQuestions(dto.questions));
    }

    @NonNull
    static QuizResult toQuizResult(@Nullable ApiDtos.QuizResult dto) {
        if (dto == null) {
            return new QuizResult("", "", 0, 0, null, Collections.emptyList());
        }
        return new QuizResult(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.insightId),
                dto.score != null ? dto.score : 0,
                dto.totalQuestions != null ? dto.totalQuestions : 0,
                dto.submittedAt,
                toQuizQuestionResults(dto.questions));
    }

    @NonNull
    static List<QuizQuestion> toQuizQuestions(@Nullable List<ApiDtos.QuizQuestion> questions) {
        List<QuizQuestion> result = new ArrayList<>();
        if (questions != null) {
            for (ApiDtos.QuizQuestion question : questions) {
                result.add(toQuizQuestion(question));
            }
        }
        return result;
    }

    @NonNull
    static QuizQuestion toQuizQuestion(@Nullable ApiDtos.QuizQuestion dto) {
        if (dto == null) {
            return new QuizQuestion("", "", 0, Collections.emptyList());
        }
        return new QuizQuestion(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.questionText),
                dto.sortOrder != null ? dto.sortOrder : 0,
                toQuizOptions(dto.options));
    }

    @NonNull
    static List<QuizOption> toQuizOptions(@Nullable List<ApiDtos.QuizOption> options) {
        List<QuizOption> result = new ArrayList<>();
        if (options != null) {
            for (ApiDtos.QuizOption option : options) {
                result.add(toQuizOption(option));
            }
        }
        return result;
    }

    @NonNull
    static QuizOption toQuizOption(@Nullable ApiDtos.QuizOption dto) {
        if (dto == null) {
            return new QuizOption("", "", 0, false);
        }
        return new QuizOption(
                valueOrEmpty(dto.id),
                valueOrEmpty(dto.optionText),
                dto.sortOrder != null ? dto.sortOrder : 0,
                Boolean.TRUE.equals(dto.isCorrect));
    }

    @NonNull
    static List<QuizQuestionResult> toQuizQuestionResults(
            @Nullable List<ApiDtos.QuizQuestionResult> questions) {
        List<QuizQuestionResult> result = new ArrayList<>();
        if (questions != null) {
            for (ApiDtos.QuizQuestionResult question : questions) {
                result.add(toQuizQuestionResult(question));
            }
        }
        return result;
    }

    @NonNull
    static Streak toStreak(@Nullable ApiDtos.Streak dto) {
        if (dto == null) {
            return new Streak(0, 0, null, false);
        }
        return new Streak(
                dto.current != null ? dto.current : 0,
                dto.longest != null ? dto.longest : 0,
                dto.lastActivityDate,
                Boolean.TRUE.equals(dto.activeToday));
    }

    @NonNull
    static ProgressPeriod toProgressPeriod(@Nullable ApiDtos.ProgressPeriod dto) {
        if (dto == null) {
            return new ProgressPeriod(null, null, 0, 0, 0);
        }
        return new ProgressPeriod(
                dto.startDate,
                dto.endDate,
                dto.activeDays != null ? dto.activeDays : 0,
                dto.challengesCompleted != null ? dto.challengesCompleted : 0,
                dto.quizzesCompleted != null ? dto.quizzesCompleted : 0);
    }

    @NonNull
    static ProgressOverview toProgressOverview(@Nullable ApiDtos.ProgressOverview dto) {
        if (dto == null) {
            return new ProgressOverview(null, null, toStreak(null), 0, 0, 0, null,
                    toProgressPeriod(null), toProgressPeriod(null));
        }
        ApiDtos.ProgressTotals totals = dto.totals;
        return new ProgressOverview(
                dto.timezone,
                dto.today,
                toStreak(dto.streak),
                totals != null && totals.activeDays != null ? totals.activeDays : 0,
                totals != null && totals.challengesCompleted != null
                        ? totals.challengesCompleted : 0,
                totals != null && totals.quizzesCompleted != null ? totals.quizzesCompleted : 0,
                totals != null ? totals.quizAveragePercent : null,
                toProgressPeriod(dto.thisWeek),
                toProgressPeriod(dto.thisMonth));
    }

    @NonNull
    static ActivityEntry toActivityEntry(@Nullable ApiDtos.ActivityItem dto) {
        if (dto == null) {
            return new ActivityEntry("", ActivityEntry.TYPE_CHALLENGE, null, null, null, null);
        }
        return new ActivityEntry(
                valueOrEmpty(dto.id),
                dto.activityType != null ? dto.activityType : ActivityEntry.TYPE_CHALLENGE,
                dto.activityDate,
                dto.completedAt,
                dto.title,
                dto.detail);
    }

    @NonNull
    static List<ActivityEntry> toActivityEntries(@Nullable List<ApiDtos.ActivityItem> items) {
        List<ActivityEntry> result = new ArrayList<>();
        if (items != null) {
            for (ApiDtos.ActivityItem item : items) {
                result.add(toActivityEntry(item));
            }
        }
        return result;
    }

    @NonNull
    static QuizQuestionResult toQuizQuestionResult(@Nullable ApiDtos.QuizQuestionResult dto) {
        if (dto == null) {
            return new QuizQuestionResult("", "", "", null, null, false,
                    Collections.emptyList());
        }
        return new QuizQuestionResult(
                valueOrEmpty(dto.questionId),
                valueOrEmpty(dto.questionText),
                valueOrEmpty(dto.explanation),
                dto.selectedOptionId,
                dto.correctOptionId,
                Boolean.TRUE.equals(dto.isCorrect),
                toQuizOptions(dto.options));
    }

    @NonNull
    private static List<ApiDtos.ChallengeLanguageVersion> safeVersions(
            @Nullable List<ApiDtos.ChallengeLanguageVersion> versions) {
        return versions != null ? versions : Collections.emptyList();
    }

    @NonNull
    private static String valueOrEmpty(@Nullable String value) {
        return value != null ? value : "";
    }

    /** First URL in free text, used for older insights without a source URL. */
    @Nullable
    private static String firstUrl(@Nullable String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = URL_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group().replaceAll("[.,;:)\\]}]+$", "");
    }
}
