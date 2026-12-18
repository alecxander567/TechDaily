package com.techdaily.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.model.ActivityEntry;
import com.techdaily.app.model.Bookmark;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;
import com.techdaily.app.model.DailyContent;
import com.techdaily.app.model.Insight;
import com.techdaily.app.model.NewsItem;
import com.techdaily.app.model.ProgressOverview;
import com.techdaily.app.model.QuizAttempt;
import com.techdaily.app.model.QuizQuestionResult;
import com.techdaily.app.model.QuizResult;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class MappersTest {

    @Test
    public void mapsChallengeWithLanguageVersions() {
        ApiDtos.Language language = new ApiDtos.Language();
        language.id = "lang-1";
        language.name = "Java";
        language.slug = "java";

        ApiDtos.ChallengeLanguageVersion version = new ApiDtos.ChallengeLanguageVersion();
        version.language = language;
        version.starterCode = "class Solution {}";

        ApiDtos.Challenge dto = new ApiDtos.Challenge();
        dto.id = "challenge-1";
        dto.title = "Two Sum";
        dto.description = "Find two numbers.";
        dto.difficulty = "MEDIUM";
        dto.category = "Arrays";
        dto.hintsCount = 2;
        dto.languageVersions = Collections.singletonList(version);

        Challenge challenge = Mappers.toChallenge(dto);

        assertEquals("challenge-1", challenge.getId());
        assertEquals("Two Sum", challenge.getTitle());
        assertEquals("MEDIUM", challenge.getDifficulty());
        assertEquals(2, challenge.getHintsCount());
        assertEquals(1, challenge.getLanguageVersions().size());
        assertEquals("Java", challenge.getLanguageVersions().get(0).getLanguage().getName());
        assertEquals("class Solution {}",
                challenge.getLanguageVersions().get(0).getStarterCode());
    }

    @Test
    public void toleratesMissingChallengeFields() {
        ApiDtos.Challenge dto = new ApiDtos.Challenge();

        Challenge challenge = Mappers.toChallenge(dto);

        assertNotNull(challenge);
        assertEquals("EASY", challenge.getDifficulty());
        assertEquals(0, challenge.getHintsCount());
        assertTrue(challenge.getLanguageVersions().isEmpty());
    }

    @Test
    public void mapsAttemptWithChallengeSummary() {
        ApiDtos.Language language = new ApiDtos.Language();
        language.id = "lang-1";
        language.name = "Python";
        language.slug = "python";

        ApiDtos.ChallengeSummary summary = new ApiDtos.ChallengeSummary();
        summary.id = "challenge-1";
        summary.title = "Reverse a String";
        summary.difficulty = "EASY";

        ApiDtos.Attempt dto = new ApiDtos.Attempt();
        dto.id = "attempt-1";
        dto.challengeId = "challenge-1";
        dto.challenge = summary;
        dto.language = language;
        dto.solutionText = "return text[::-1]";
        dto.status = ChallengeAttempt.STATUS_COMPLETED;

        ChallengeAttempt attempt = Mappers.toAttempt(dto);

        assertEquals("attempt-1", attempt.getId());
        assertEquals("Reverse a String", attempt.getChallengeTitle());
        assertEquals("Python", attempt.getLanguage().getName());
        assertTrue(attempt.isCompleted());
    }

    @Test
    public void mapsNullListsToEmptyLists() {
        List<Challenge> challenges = Mappers.toChallenges(null);
        assertTrue(challenges.isEmpty());
        assertTrue(Mappers.toHints(null).isEmpty());
        assertTrue(Mappers.toAttempts(null).isEmpty());
        assertTrue(Mappers.toInsights(null).isEmpty());
        assertTrue(Mappers.toCategories(null).isEmpty());
        assertTrue(Mappers.toBookmarks(null).isEmpty());
        assertTrue(Mappers.toNewsItems(null).isEmpty());
        assertTrue(Mappers.toQuizQuestions(null).isEmpty());
        assertTrue(Mappers.toQuizOptions(null).isEmpty());
        assertTrue(Mappers.toQuizQuestionResults(null).isEmpty());
        assertTrue(Mappers.toActivityEntries(null).isEmpty());
    }

    @Test
    public void mapsQuizAttemptWithQuestionsAndOptions() {
        ApiDtos.QuizOption option = new ApiDtos.QuizOption();
        option.id = "option-1";
        option.optionText = "A hash map";
        option.sortOrder = 1;

        ApiDtos.QuizQuestion question = new ApiDtos.QuizQuestion();
        question.id = "question-1";
        question.questionText = "Which structure gives O(1) lookups?";
        question.sortOrder = 1;
        question.options = Collections.singletonList(option);

        ApiDtos.QuizAttempt dto = new ApiDtos.QuizAttempt();
        dto.id = "attempt-1";
        dto.insightId = "insight-1";
        dto.totalQuestions = 1;
        dto.questions = Collections.singletonList(question);

        QuizAttempt attempt = Mappers.toQuizAttempt(dto);

        assertEquals("attempt-1", attempt.getId());
        assertEquals(1, attempt.getTotalQuestions());
        assertEquals(1, attempt.getQuestions().size());
        assertEquals("Which structure gives O(1) lookups?",
                attempt.getQuestions().get(0).getQuestionText());
        assertEquals("A hash map", attempt.getQuestions().get(0).getOptions().get(0)
                .getOptionText());
        assertFalse(attempt.isSubmitted());
    }

    @Test
    public void mapsQuizResultWithAnswerKeysAndExplanations() {
        ApiDtos.QuizOption correct = new ApiDtos.QuizOption();
        correct.id = "option-1";
        correct.optionText = "A hash map";
        correct.isCorrect = true;

        ApiDtos.QuizOption wrong = new ApiDtos.QuizOption();
        wrong.id = "option-2";
        wrong.optionText = "A linked list";
        wrong.isCorrect = false;

        ApiDtos.QuizQuestionResult question = new ApiDtos.QuizQuestionResult();
        question.questionId = "question-1";
        question.questionText = "Which structure gives O(1) lookups?";
        question.explanation = "Hash maps index by key.";
        question.selectedOptionId = "option-2";
        question.correctOptionId = "option-1";
        question.isCorrect = false;
        question.options = List.of(correct, wrong);

        ApiDtos.QuizResult dto = new ApiDtos.QuizResult();
        dto.id = "attempt-1";
        dto.insightId = "insight-1";
        dto.score = 0;
        dto.totalQuestions = 1;
        dto.submittedAt = "2026-12-16T10:00:00.000Z";
        dto.questions = Collections.singletonList(question);

        QuizResult result = Mappers.toQuizResult(dto);

        assertEquals(0, result.getScore());
        assertEquals(1, result.getQuestions().size());
        QuizQuestionResult mapped = result.getQuestions().get(0);
        assertFalse(mapped.isCorrect());
        assertEquals("A hash map", mapped.getCorrectOptionText());
        assertEquals("A linked list", mapped.getSelectedOptionText());
        assertEquals("Hash maps index by key.", mapped.getExplanation());
    }

    @Test
    public void mapsInsightWithCategoryAndBookmark() {
        ApiDtos.InsightCategory category = new ApiDtos.InsightCategory();
        category.id = "cat-1";
        category.name = "Databases";
        category.slug = "databases";

        ApiDtos.Insight dto = new ApiDtos.Insight();
        dto.id = "insight-1";
        dto.title = "Indexes";
        dto.category = category;
        dto.introduction = "Intro";
        dto.body = "Body";
        dto.practicalExample = "Example";
        dto.realWorldApplication = "Application";
        dto.keyTakeaway = "Takeaway";
        dto.estimatedReadMinutes = 4;
        dto.bookmarkId = "bookmark-1";
        dto.sourceUrl = "https://github.com/acme/indexes";

        Insight insight = Mappers.toInsight(dto);

        assertEquals("insight-1", insight.getId());
        assertEquals("Databases", insight.getCategory().getName());
        assertEquals("Body", insight.getBody());
        assertEquals(4, insight.getEstimatedReadMinutes());
        assertEquals("https://github.com/acme/indexes", insight.getSourceUrl());
        assertTrue(insight.isBookmarked());
    }

    @Test
    public void fallsBackToTheUrlInsideTheRealWorldApplication() {
        ApiDtos.Insight dto = new ApiDtos.Insight();
        dto.id = "insight-1";
        dto.title = "Indexes";
        dto.realWorldApplication = "Explore the source at https://github.com/acme/indexes. Topics: sql.";

        Insight insight = Mappers.toInsight(dto);

        assertEquals("https://github.com/acme/indexes", insight.getSourceUrl());
    }

    @Test
    public void toleratesMissingInsightFields() {
        Insight insight = Mappers.toInsight(null);

        assertNotNull(insight);
        assertEquals(0, insight.getEstimatedReadMinutes());
        assertFalse(insight.isBookmarked());
    }

    @Test
    public void mapsBookmarkWithInsightSummary() {
        ApiDtos.Insight insight = new ApiDtos.Insight();
        insight.id = "insight-1";
        insight.title = "Indexes";

        ApiDtos.Bookmark dto = new ApiDtos.Bookmark();
        dto.id = "bookmark-1";
        dto.targetType = Bookmark.TARGET_INSIGHT;
        dto.targetId = "insight-1";
        dto.insight = insight;

        Bookmark bookmark = Mappers.toBookmark(dto);

        assertEquals("bookmark-1", bookmark.getId());
        assertEquals(Bookmark.TARGET_INSIGHT, bookmark.getTargetType());
        assertEquals("Indexes", bookmark.getInsight().getTitle());
    }

    @Test
    public void mapsDailyContentWithChallengeAndInsight() {
        ApiDtos.Challenge challenge = new ApiDtos.Challenge();
        challenge.id = "challenge-1";
        challenge.title = "Two Sum";

        ApiDtos.Insight insight = new ApiDtos.Insight();
        insight.id = "insight-1";
        insight.title = "Indexes";

        ApiDtos.DailyContent dto = new ApiDtos.DailyContent();
        dto.date = "2026-12-15";
        dto.timezonePolicy = "Asia/Manila";
        dto.challenge = challenge;
        dto.insight = insight;

        DailyContent content = Mappers.toDailyContent(dto);

        assertEquals("2026-12-15", content.getDate());
        assertNotNull(content.getChallenge());
        assertEquals("Two Sum", content.getChallenge().getTitle());
        assertNotNull(content.getInsight());
        assertEquals("Indexes", content.getInsight().getTitle());
    }

    @Test
    public void mapsNewsItemAndFallsBackToTheDiscussionLink() {
        ApiDtos.NewsItem dto = new ApiDtos.NewsItem();
        dto.id = "news-1";
        dto.hnId = 7;
        dto.rank = 1;
        dto.title = "A story";
        dto.author = "alice";
        dto.score = 42;
        dto.commentsCount = 5;
        dto.imageUrl = "https://cdn.example.com/story.png";
        dto.discussionUrl = "https://news.ycombinator.com/item?id=7";

        NewsItem item = Mappers.toNewsItem(dto);

        assertEquals("A story", item.getTitle());
        assertEquals(42, item.getScore());
        assertEquals(5, item.getCommentsCount());
        assertEquals("https://cdn.example.com/story.png", item.getImageUrl());
        assertEquals("https://news.ycombinator.com/item?id=7", item.getBestLink());
    }

    @Test
    public void prefersTheArticleLinkOverTheDiscussion() {
        ApiDtos.NewsItem dto = new ApiDtos.NewsItem();
        dto.title = "A story";
        dto.url = "https://example.com/article";
        dto.discussionUrl = "https://news.ycombinator.com/item?id=7";

        assertEquals("https://example.com/article", Mappers.toNewsItem(dto).getBestLink());
    }

    @Test
    public void mapsProgressOverviewWithStreakAndPeriods() {
        ApiDtos.Streak streak = new ApiDtos.Streak();
        streak.current = 3;
        streak.longest = 7;
        streak.lastActivityDate = "2026-12-18";
        streak.activeToday = true;

        ApiDtos.ProgressTotals totals = new ApiDtos.ProgressTotals();
        totals.activeDays = 12;
        totals.challengesCompleted = 5;
        totals.quizzesCompleted = 4;
        totals.quizAveragePercent = 75;

        ApiDtos.ProgressPeriod week = new ApiDtos.ProgressPeriod();
        week.startDate = "2026-12-14";
        week.endDate = "2026-12-20";
        week.activeDays = 2;
        week.challengesCompleted = 1;
        week.quizzesCompleted = 1;

        ApiDtos.ProgressOverview dto = new ApiDtos.ProgressOverview();
        dto.timezone = "Asia/Manila";
        dto.today = "2026-12-18";
        dto.streak = streak;
        dto.totals = totals;
        dto.thisWeek = week;
        dto.thisMonth = week;

        ProgressOverview overview = Mappers.toProgressOverview(dto);

        assertEquals("Asia/Manila", overview.getTimezone());
        assertEquals(3, overview.getStreak().getCurrent());
        assertEquals(7, overview.getStreak().getLongest());
        assertTrue(overview.getStreak().isActiveToday());
        assertEquals(12, overview.getActiveDays());
        assertEquals(5, overview.getChallengesCompleted());
        assertEquals(Integer.valueOf(75), overview.getQuizAveragePercent());
        assertEquals(2, overview.getThisWeek().getActiveDays());
        assertEquals("2026-12-14", overview.getThisWeek().getStartDate());
    }

    @Test
    public void toleratesMissingProgressFields() {
        ProgressOverview overview = Mappers.toProgressOverview(null);

        assertEquals(0, overview.getStreak().getCurrent());
        assertEquals(0, overview.getActiveDays());
        assertNull(overview.getQuizAveragePercent());
        assertEquals(0, overview.getThisMonth().getQuizzesCompleted());
    }

    @Test
    public void mapsActivityEntries() {
        ApiDtos.ActivityItem dto = new ApiDtos.ActivityItem();
        dto.id = "activity-1";
        dto.activityType = ActivityEntry.TYPE_QUIZ;
        dto.activityDate = "2026-12-18";
        dto.title = "Indexes";
        dto.detail = "3 of 4 correct";

        ActivityEntry entry = Mappers.toActivityEntry(dto);

        assertEquals("activity-1", entry.getId());
        assertFalse(entry.isChallenge());
        assertEquals("Indexes", entry.getTitle());
        assertEquals("3 of 4 correct", entry.getDetail());
    }
}
