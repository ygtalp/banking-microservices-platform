package com.banking.aml.repository;

import com.banking.aml.model.SanctionMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import com.banking.aml.config.JpaAuditingConfig;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("SanctionMatchRepository Database Tests")
class SanctionMatchRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("sanction_match_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private SanctionMatchRepository sanctionMatchRepository;

    private SanctionMatch match1;
    private SanctionMatch match2;
    private SanctionMatch match3;

    @BeforeEach
    void setUp() {
        sanctionMatchRepository.deleteAll();

        match1 = SanctionMatch.builder()
                .matchId("SM-001")
                .accountNumber("ACC-123")
                .customerName("John Doe")
                .nationalId("12345678901")
                .sanctionedName("John D. Doe")
                .sanctionedEntityId("OFAC-12345")
                .sanctionList("OFAC")
                .matchScore(85)
                .matchStatus("POTENTIAL")
                .matchReason("Name similarity: 85%")
                .alertId("AML-123")
                .build();

        match2 = SanctionMatch.builder()
                .matchId("SM-002")
                .accountNumber("ACC-456")
                .customerName("Jane Smith")
                .nationalId("98765432109")
                .sanctionedName("Jane D. Smith")
                .sanctionedEntityId("EU-98765")
                .sanctionList("EU")
                .matchScore(95)
                .matchStatus("CONFIRMED")
                .matchReason("Name and DOB match: 95%")
                .reviewedBy("compliance@bank.com")
                .reviewedAt(LocalDateTime.now())
                .build();

        match3 = SanctionMatch.builder()
                .matchId("SM-003")
                .accountNumber("ACC-123")
                .customerName("Bob Johnson")
                .nationalId("55555555555")
                .sanctionedName("Robert Johnson")
                .sanctionedEntityId("UN-55555")
                .sanctionList("UN")
                .matchScore(45)
                .matchStatus("FALSE_POSITIVE")
                .matchReason("Low similarity score")
                .reviewedBy("reviewer@bank.com")
                .reviewedAt(LocalDateTime.now().minusDays(1))
                .build();

        sanctionMatchRepository.saveAll(Arrays.asList(match1, match2, match3));
    }

    @Test
    @DisplayName("Should save sanction match successfully")
    void should_SaveMatch_When_ValidEntity() {
        // Arrange
        SanctionMatch newMatch = SanctionMatch.builder()
                .matchId("SM-NEW")
                .accountNumber("ACC-NEW")
                .customerName("Test Customer")
                .sanctionedName("Test Sanction")
                .sanctionList("OFAC")
                .matchScore(75)
                .matchStatus("POTENTIAL")
                .build();

        // Act
        SanctionMatch saved = sanctionMatchRepository.save(newMatch);

        // Assert
        assertThat(saved.getMatchId()).isEqualTo("SM-NEW");
        assertThat(saved.getSanctionList()).isEqualTo("OFAC");
    }

    @Test
    @DisplayName("Should find matches by account number ordered by created date")
    void should_FindMatches_When_AccountNumberProvided() {
        // Act
        List<SanctionMatch> matches = sanctionMatchRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-123");

        // Assert
        assertThat(matches).hasSize(2); // match1 and match3
        assertThat(matches).extracting("accountNumber").containsOnly("ACC-123");
    }

    @Test
    @DisplayName("Should find matches by match status ordered by created date")
    void should_FindMatches_When_MatchStatusProvided() {
        // Act
        List<SanctionMatch> potentialMatches = sanctionMatchRepository.findByMatchStatusOrderByCreatedAtDesc("POTENTIAL");

        // Assert
        assertThat(potentialMatches).hasSize(1);
        assertThat(potentialMatches.get(0).getMatchStatus()).isEqualTo("POTENTIAL");
    }

    @Test
    @DisplayName("Should find matches by sanction list ordered by created date")
    void should_FindMatches_When_SanctionListProvided() {
        // Act
        List<SanctionMatch> ofacMatches = sanctionMatchRepository.findBySanctionListOrderByCreatedAtDesc("OFAC");

        // Assert
        assertThat(ofacMatches).hasSize(1);
        assertThat(ofacMatches.get(0).getSanctionList()).isEqualTo("OFAC");
    }

    @Test
    @DisplayName("Should find potential matches above minimum score")
    void should_FindPotentialMatches_When_MinScoreProvided() {
        // Act
        List<SanctionMatch> highScoreMatches = sanctionMatchRepository.findPotentialMatches(80);

        // Assert
        assertThat(highScoreMatches).hasSize(1); // Only match1 (score 85, not reviewed)
        assertThat(highScoreMatches.get(0).getMatchScore()).isGreaterThanOrEqualTo(80);
        assertThat(highScoreMatches.get(0).getReviewedAt()).isNull();
    }

    @Test
    @DisplayName("Should find matches by national ID ordered by created date")
    void should_FindMatches_When_NationalIdProvided() {
        // Act
        List<SanctionMatch> matches = sanctionMatchRepository.findByNationalIdOrderByCreatedAtDesc("12345678901");

        // Assert
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getNationalId()).isEqualTo("12345678901");
    }

    @Test
    @DisplayName("Should count matches by match status")
    void should_CountMatches_When_MatchStatusProvided() {
        // Act
        Long count = sanctionMatchRepository.countByMatchStatus("POTENTIAL");

        // Assert
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Should find unreviewed matches ordered by score")
    void should_FindUnreviewedMatches_When_NotReviewed() {
        // Act
        List<SanctionMatch> unreviewed = sanctionMatchRepository.findUnreviewedMatches();

        // Assert
        assertThat(unreviewed).hasSize(1); // Only match1
        assertThat(unreviewed.get(0).getReviewedAt()).isNull();
    }

    @Test
    @DisplayName("Should update match successfully")
    void should_UpdateMatch_When_Reviewed() {
        // Arrange
        SanctionMatch match = sanctionMatchRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-123").get(0);
        match.setMatchStatus("CONFIRMED");
        match.setReviewedBy("compliance@bank.com");
        match.setReviewedAt(LocalDateTime.now());

        // Act
        sanctionMatchRepository.save(match);
        SanctionMatch updated = sanctionMatchRepository.findById(match.getMatchId()).orElseThrow();

        // Assert
        assertThat(updated.getMatchStatus()).isEqualTo("CONFIRMED");
        assertThat(updated.getReviewedBy()).isEqualTo("compliance@bank.com");
        assertThat(updated.getReviewedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should delete match successfully")
    void should_DeleteMatch_When_Requested() {
        // Arrange
        SanctionMatch match = sanctionMatchRepository.findById("SM-001").orElseThrow();

        // Act
        sanctionMatchRepository.delete(match);
        List<SanctionMatch> remaining = sanctionMatchRepository.findAll();

        // Assert
        assertThat(remaining).hasSize(2);
    }

    @Test
    @DisplayName("Should count all matches")
    void should_CountAllMatches_When_Called() {
        // Act
        long count = sanctionMatchRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all matches")
    void should_FindAllMatches_When_Called() {
        // Act
        List<SanctionMatch> all = sanctionMatchRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle matches from different sanction lists")
    void should_HandleMultipleSanctionLists_When_Queried() {
        // Act
        List<SanctionMatch> ofacMatches = sanctionMatchRepository.findBySanctionListOrderByCreatedAtDesc("OFAC");
        List<SanctionMatch> euMatches = sanctionMatchRepository.findBySanctionListOrderByCreatedAtDesc("EU");
        List<SanctionMatch> unMatches = sanctionMatchRepository.findBySanctionListOrderByCreatedAtDesc("UN");

        // Assert
        assertThat(ofacMatches).hasSize(1);
        assertThat(euMatches).hasSize(1);
        assertThat(unMatches).hasSize(1);
    }

    @Test
    @DisplayName("Should handle matches with different statuses")
    void should_HandleMultipleStatuses_When_Queried() {
        // Act
        Long potentialCount = sanctionMatchRepository.countByMatchStatus("POTENTIAL");
        Long confirmedCount = sanctionMatchRepository.countByMatchStatus("CONFIRMED");
        Long falsePositiveCount = sanctionMatchRepository.countByMatchStatus("FALSE_POSITIVE");

        // Assert
        assertThat(potentialCount).isEqualTo(1);
        assertThat(confirmedCount).isEqualTo(1);
        assertThat(falsePositiveCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Should find potential matches with different thresholds")
    void should_FindPotentialMatches_When_DifferentThresholds() {
        // Act
        List<SanctionMatch> above50 = sanctionMatchRepository.findPotentialMatches(50);
        List<SanctionMatch> above90 = sanctionMatchRepository.findPotentialMatches(90);

        // Assert
        assertThat(above50).hasSize(1); // match1 (85 score, not reviewed)
        assertThat(above90).isEmpty(); // match1 is 85, below 90
    }

    @Test
    @DisplayName("Should handle matches without alert ID")
    void should_HandleNullAlertId_When_Saved() {
        // Arrange
        SanctionMatch matchWithoutAlert = SanctionMatch.builder()
                .matchId("SM-NO-ALERT")
                .accountNumber("ACC-777")
                .customerName("Test Customer")
                .sanctionedName("Test Sanction")
                .sanctionList("OFAC")
                .matchScore(60)
                .matchStatus("POTENTIAL")
                .build();

        // Act
        SanctionMatch saved = sanctionMatchRepository.save(matchWithoutAlert);
        SanctionMatch found = sanctionMatchRepository.findById(saved.getMatchId()).orElseThrow();

        // Assert
        assertThat(found.getAlertId()).isNull();
    }

    @Test
    @DisplayName("Should order potential matches by score descending")
    void should_OrderByScoreDesc_When_FindingPotentialMatches() {
        // Arrange
        SanctionMatch lowScore = SanctionMatch.builder()
                .matchId("SM-LOW")
                .accountNumber("ACC-888")
                .customerName("Low Score")
                .sanctionedName("Low Score Sanction")
                .sanctionList("OFAC")
                .matchScore(65)
                .matchStatus("POTENTIAL")
                .build();
        sanctionMatchRepository.save(lowScore);

        // Act
        List<SanctionMatch> potentialMatches = sanctionMatchRepository.findPotentialMatches(60);

        // Assert
        assertThat(potentialMatches).hasSize(2);
        assertThat(potentialMatches.get(0).getMatchScore())
                .isGreaterThanOrEqualTo(potentialMatches.get(1).getMatchScore());
    }

    @Test
    @DisplayName("Should handle match reason text")
    void should_HandleMatchReason_When_Saved() {
        // Arrange
        String matchReason = "Match detected based on fuzzy name matching with 85% similarity";

        // Act
        SanctionMatch match = sanctionMatchRepository.findById("SM-001").orElseThrow();

        // Assert
        assertThat(match.getMatchReason()).isNotNull();
        assertThat(match.getMatchReason()).contains("similarity");
    }

    @Test
    @DisplayName("Should handle sanctioned entity ID")
    void should_HandleSanctionedEntityId_When_Saved() {
        // Act
        SanctionMatch match = sanctionMatchRepository.findById("SM-001").orElseThrow();

        // Assert
        assertThat(match.getSanctionedEntityId()).isEqualTo("OFAC-12345");
    }

    @Test
    @DisplayName("Should handle customer and sanctioned name")
    void should_HandleNames_When_Saved() {
        // Act
        SanctionMatch match = sanctionMatchRepository.findById("SM-001").orElseThrow();

        // Assert
        assertThat(match.getCustomerName()).isEqualTo("John Doe");
        assertThat(match.getSanctionedName()).isEqualTo("John D. Doe");
    }
}
