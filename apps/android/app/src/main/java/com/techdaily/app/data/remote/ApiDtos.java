package com.techdaily.app.data.remote;

import java.util.List;

/**
 * Wire format for the TechDaily REST API. These classes only carry data; the
 * repository layer maps them to domain models.
 */
public final class ApiDtos {

    private ApiDtos() {
    }

    public static final class Tokens {
        public String accessToken;
        public String refreshToken;
        public String tokenType;
        public String expiresIn;
    }

    public static final class Language {
        public String id;
        public String name;
        public String slug;
    }

    public static final class Preferences {
        public String experienceLevel;
        public String preferredLanguageId;
        public Language preferredLanguage;
        public String challengeDifficulty;
        public boolean reminderEnabled;
        public String reminderTime;
        public String timezone;
    }

    public static final class User {
        public String id;
        public String email;
        public String displayName;
        public String role;
        public String createdAt;
        public String updatedAt;
        public Preferences preferences;
    }

    public static final class AuthResponse {
        public User user;
        public Tokens tokens;
    }

    public static final class UserResponse {
        public User user;
    }

    public static final class PreferencesResponse {
        public Preferences preferences;
    }

    public static final class LanguagesResponse {
        public List<Language> languages;
    }

    public static final class ErrorDetail {
        public String code;
        public String message;
    }

    public static final class ErrorBody {
        public ErrorDetail error;
    }

    public static final class LoginRequest {
        public String email;
        public String password;
    }

    public static final class RegisterRequest {
        public String email;
        public String password;
        public String displayName;
    }

    public static final class RefreshRequest {
        public String refreshToken;
    }

    public static final class UpdateProfileRequest {
        public String displayName;
    }

    public static final class UpdatePreferencesRequest {
        public String experienceLevel;
        public String preferredLanguageId;
        public String challengeDifficulty;
        public Boolean reminderEnabled;
        public String reminderTime;
        public String timezone;
    }

    public static final class ChallengeLanguageVersion {
        public Language language;
        public String starterCode;
    }

    public static final class Challenge {
        public String id;
        public String title;
        public String description;
        public String difficulty;
        public String category;
        public String publishedAt;
        public String requirements;
        public String examples;
        public Integer hintsCount;
        public List<ChallengeLanguageVersion> languageVersions;
    }

    public static final class ChallengeSummary {
        public String id;
        public String title;
        public String difficulty;
    }

    public static final class Hint {
        public String id;
        public String content;
        public Integer sortOrder;
    }

    public static final class Attempt {
        public String id;
        public String challengeId;
        public ChallengeSummary challenge;
        public String languageId;
        public Language language;
        public String solutionText;
        public String status;
        public String verdict;
        public String reviewFeedback;
        public String reviewedAt;
        public String startedAt;
        public String completedAt;
        public String updatedAt;
    }

    public static final class ChallengeListResponse {
        public List<Challenge> items;
    }

    public static final class ChallengeDetailResponse {
        public Challenge challenge;
    }

    public static final class DailyContent {
        public String date;
        public String timezonePolicy;
        public Challenge challenge;
        public Insight insight;
    }

    public static final class DailyContentResponse {
        public DailyContent dailyContent;
    }

    public static final class HintsResponse {
        public List<Hint> hints;
    }

    public static final class SolutionResponse {
        public String languageId;
        public String solution;
    }

    public static final class AttemptResponse {
        public Attempt attempt;
    }

    public static final class AttemptListResponse {
        public List<Attempt> attempts;
    }

    public static final class AttemptHistoryResponse {
        public List<Attempt> items;
    }

    public static final class CodeExecutionRequest {
        public String languageId;
        public String code;
        public String stdin;
    }

    public static final class CodeExecution {
        public String language;
        public String stdout;
        public String stderr;
        public String compileOutput;
        public Integer exitCode;
        public String signal;
        public String status;
        public Boolean timedOut;
    }

    public static final class CodeExecutionResponse {
        public CodeExecution execution;
    }

    public static final class InsightCategory {
        public String id;
        public String name;
        public String slug;
        public Integer insightsCount;
    }

    public static final class Insight {
        public String id;
        public String title;
        public InsightCategory category;
        public String introduction;
        public String body;
        public String practicalExample;
        public String realWorldApplication;
        public String keyTakeaway;
        public Integer estimatedReadMinutes;
        public String publishedAt;
        public Boolean isBookmarked;
        public String bookmarkId;
        public String sourceUrl;
    }

    public static final class InsightListResponse {
        public List<Insight> items;
    }

    public static final class InsightDetailResponse {
        public Insight insight;
    }

    public static final class CategoriesResponse {
        public List<InsightCategory> categories;
    }

    public static final class Bookmark {
        public String id;
        public String targetType;
        public String targetId;
        public String createdAt;
        public Insight insight;
    }

    public static final class BookmarkListResponse {
        public List<Bookmark> items;
    }

    public static final class BookmarkResponse {
        public Bookmark bookmark;
    }

    public static final class CreateBookmarkRequest {
        public String targetType;
        public String targetId;
    }

    public static final class NewsItem {
        public String id;
        public Integer hnId;
        public Integer rank;
        public String title;
        public String url;
        public String imageUrl;
        public String author;
        public Integer score;
        public Integer commentsCount;
        public String storyTime;
        public String discussionUrl;
    }

    public static final class NewsList {
        public String date;
        public String timezonePolicy;
        public List<NewsItem> items;
    }

    public static final class NewsListResponse {
        public NewsList news;
    }

    public static final class SaveAttemptRequest {
        public String languageId;
        public String solutionText;
    }

    public static final class CompleteChallengeRequest {
        public String languageId;
    }

    public static final class QuizOption {
        public String id;
        public String optionText;
        public Integer sortOrder;
        public Boolean isCorrect;
    }

    public static final class QuizQuestion {
        public String id;
        public String questionText;
        public Integer sortOrder;
        public List<QuizOption> options;
    }

    public static final class QuizAttempt {
        public String id;
        public String insightId;
        public Integer score;
        public Integer totalQuestions;
        public String startedAt;
        public String submittedAt;
        public List<QuizQuestion> questions;
    }

    public static final class QuizQuestionResult {
        public String questionId;
        public String questionText;
        public String explanation;
        public String selectedOptionId;
        public String correctOptionId;
        public Boolean isCorrect;
        public List<QuizOption> options;
    }

    public static final class QuizResult {
        public String id;
        public String insightId;
        public Integer score;
        public Integer totalQuestions;
        public String startedAt;
        public String submittedAt;
        public List<QuizQuestionResult> questions;
    }

    public static final class QuizAttemptResponse {
        public QuizAttempt attempt;
    }

    public static final class QuizResultResponse {
        public QuizResult result;
    }

    public static final class QuizResponseItem {
        public String questionId;
        public String selectedOptionId;
    }

    public static final class SubmitQuizRequest {
        public List<QuizResponseItem> responses;
    }

    public static final class Streak {
        public String timezone;
        public String today;
        public Integer current;
        public Integer longest;
        public String lastActivityDate;
        public Boolean activeToday;
    }

    public static final class ProgressTotals {
        public Integer activeDays;
        public Integer challengesCompleted;
        public Integer quizzesCompleted;
        public Integer quizAveragePercent;
    }

    public static final class ProgressPeriod {
        public String startDate;
        public String endDate;
        public Integer activeDays;
        public Integer challengesCompleted;
        public Integer quizzesCompleted;
    }

    public static final class ProgressOverview {
        public String timezone;
        public String today;
        public Streak streak;
        public ProgressTotals totals;
        public ProgressPeriod thisWeek;
        public ProgressPeriod thisMonth;
    }

    public static final class ProgressOverviewResponse {
        public ProgressOverview overview;
    }

    public static final class ActivityItem {
        public String id;
        public String activityType;
        public String activityDate;
        public String completedAt;
        public String referenceId;
        public String title;
        public String detail;
    }

    public static final class ProgressHistoryResponse {
        public List<ActivityItem> items;
    }

    public static final class StreakResponse {
        public Streak streak;
    }
}
