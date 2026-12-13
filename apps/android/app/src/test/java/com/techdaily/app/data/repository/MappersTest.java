package com.techdaily.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.techdaily.app.data.remote.ApiDtos;
import com.techdaily.app.model.Challenge;
import com.techdaily.app.model.ChallengeAttempt;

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
    }
}
