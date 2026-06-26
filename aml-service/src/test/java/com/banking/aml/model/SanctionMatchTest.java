package com.banking.aml.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SanctionMatch Entity Tests")
class SanctionMatchTest {

    @Test
    @DisplayName("Should build sanction match with all fields")
    void should_BuildSanctionMatch_When_AllFieldsProvided() {
        // Arrange & Act
        LocalDateTime reviewedAt = LocalDateTime.now();
        SanctionMatch match = SanctionMatch.builder()
                .matchId("SM-123456789012")
                .accountNumber("ACC-123")
                .customerName("John Doe")
                .nationalId("12345678901")
                .sanctionedName("John D. Doe")
                .sanctionedEntityId("OFAC-12345")
                .sanctionList("OFAC")
                .matchScore(85)
                .matchStatus("POTENTIAL")
                .matchReason("Name similarity: 85%")
                .alertId("AML-123456")
                .reviewedBy("reviewer@bank.com")
                .reviewedAt(reviewedAt)
                .build();

        // Assert
        assertThat(match.getMatchId()).isEqualTo("SM-123456789012");
        assertThat(match.getAccountNumber()).isEqualTo("ACC-123");
        assertThat(match.getCustomerName()).isEqualTo("John Doe");
        assertThat(match.getNationalId()).isEqualTo("12345678901");
        assertThat(match.getSanctionedName()).isEqualTo("John D. Doe");
        assertThat(match.getSanctionedEntityId()).isEqualTo("OFAC-12345");
        assertThat(match.getSanctionList()).isEqualTo("OFAC");
        assertThat(match.getMatchScore()).isEqualTo(85);
        assertThat(match.getMatchStatus()).isEqualTo("POTENTIAL");
        assertThat(match.getMatchReason()).isEqualTo("Name similarity: 85%");
        assertThat(match.getAlertId()).isEqualTo("AML-123456");
        assertThat(match.getReviewedBy()).isEqualTo("reviewer@bank.com");
        assertThat(match.getReviewedAt()).isEqualTo(reviewedAt);
    }

    @Test
    @DisplayName("Should generate match ID on pre-persist")
    void should_GenerateMatchId_When_PrePersistCalled() {
        // Arrange
        SanctionMatch match = new SanctionMatch();

        // Act
        match.prePersist();

        // Assert
        assertThat(match.getMatchId()).isNotNull();
        assertThat(match.getMatchId()).startsWith("SM-");
    }

    @Test
    @DisplayName("Should set default status to POTENTIAL on pre-persist")
    void should_SetDefaultStatus_When_PrePersistCalled() {
        // Arrange
        SanctionMatch match = new SanctionMatch();

        // Act
        match.prePersist();

        // Assert
        assertThat(match.getMatchStatus()).isEqualTo("POTENTIAL");
    }

    @Test
    @DisplayName("Should not override existing match ID on pre-persist")
    void should_KeepExistingMatchId_When_PrePersistCalled() {
        // Arrange
        SanctionMatch match = SanctionMatch.builder()
                .matchId("SM-CUSTOM-12345")
                .build();

        // Act
        match.prePersist();

        // Assert
        assertThat(match.getMatchId()).isEqualTo("SM-CUSTOM-12345");
    }

    @Test
    @DisplayName("Should not override existing match status on pre-persist")
    void should_KeepExistingStatus_When_PrePersistCalled() {
        // Arrange
        SanctionMatch match = SanctionMatch.builder()
                .matchStatus("CONFIRMED")
                .build();

        // Act
        match.prePersist();

        // Assert
        assertThat(match.getMatchStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("Should handle match score at lower boundary")
    void should_HandleMatchScore_When_Zero() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchScore(0)
                .build();

        // Assert
        assertThat(match.getMatchScore()).isEqualTo(0);
    }

    @Test
    @DisplayName("Should handle match score at upper boundary")
    void should_HandleMatchScore_When_Maximum() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchScore(100)
                .build();

        // Assert
        assertThat(match.getMatchScore()).isEqualTo(100);
    }

    @Test
    @DisplayName("Should handle match score in middle range")
    void should_HandleMatchScore_When_MiddleRange() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchScore(50)
                .build();

        // Assert
        assertThat(match.getMatchScore()).isEqualTo(50);
    }

    @Test
    @DisplayName("Should handle POTENTIAL match status")
    void should_HandlePotentialStatus_When_Set() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchStatus("POTENTIAL")
                .build();

        // Assert
        assertThat(match.getMatchStatus()).isEqualTo("POTENTIAL");
    }

    @Test
    @DisplayName("Should handle CONFIRMED match status")
    void should_HandleConfirmedStatus_When_Set() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchStatus("CONFIRMED")
                .build();

        // Assert
        assertThat(match.getMatchStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("Should handle FALSE_POSITIVE match status")
    void should_HandleFalsePositiveStatus_When_Set() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchStatus("FALSE_POSITIVE")
                .build();

        // Assert
        assertThat(match.getMatchStatus()).isEqualTo("FALSE_POSITIVE");
    }

    @Test
    @DisplayName("Should handle OFAC sanction list")
    void should_HandleOFAC_When_SanctionListSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionList("OFAC")
                .build();

        // Assert
        assertThat(match.getSanctionList()).isEqualTo("OFAC");
    }

    @Test
    @DisplayName("Should handle EU sanction list")
    void should_HandleEU_When_SanctionListSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionList("EU")
                .build();

        // Assert
        assertThat(match.getSanctionList()).isEqualTo("EU");
    }

    @Test
    @DisplayName("Should handle UN sanction list")
    void should_HandleUN_When_SanctionListSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionList("UN")
                .build();

        // Assert
        assertThat(match.getSanctionList()).isEqualTo("UN");
    }

    @Test
    @DisplayName("Should handle UK sanction list")
    void should_HandleUK_When_SanctionListSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionList("UK")
                .build();

        // Assert
        assertThat(match.getSanctionList()).isEqualTo("UK");
    }

    @Test
    @DisplayName("Should handle INTERPOL sanction list")
    void should_HandleINTERPOL_When_SanctionListSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionList("INTERPOL")
                .build();

        // Assert
        assertThat(match.getSanctionList()).isEqualTo("INTERPOL");
    }

    @Test
    @DisplayName("Should handle review information")
    void should_HandleReviewInfo_When_MatchReviewed() {
        // Arrange
        LocalDateTime reviewTime = LocalDateTime.now();

        // Act
        SanctionMatch match = SanctionMatch.builder()
                .reviewedBy("compliance@bank.com")
                .reviewedAt(reviewTime)
                .build();

        // Assert
        assertThat(match.getReviewedBy()).isEqualTo("compliance@bank.com");
        assertThat(match.getReviewedAt()).isEqualTo(reviewTime);
    }

    @Test
    @DisplayName("Should handle alert ID linkage")
    void should_LinkToAlert_When_AlertIdSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .alertId("AML-987654321098")
                .build();

        // Assert
        assertThat(match.getAlertId()).isEqualTo("AML-987654321098");
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .accountNumber("ACC-123")
                .customerName("John Doe")
                .sanctionedName("John D. Doe")
                .sanctionList("OFAC")
                .matchScore(75)
                .build();

        // Assert
        assertThat(match.getNationalId()).isNull();
        assertThat(match.getSanctionedEntityId()).isNull();
        assertThat(match.getMatchReason()).isNull();
        assertThat(match.getAlertId()).isNull();
        assertThat(match.getReviewedBy()).isNull();
        assertThat(match.getReviewedAt()).isNull();
    }

    @Test
    @DisplayName("Should handle long match reason text")
    void should_HandleLongMatchReason_When_Set() {
        // Arrange
        String longReason = "Match detected based on fuzzy name matching algorithm. " +
                "Customer name 'John Doe' matches sanctioned entity 'John D. Doe' with 85% similarity. " +
                "Additional factors: Same date of birth, similar address, matching nationality. " +
                "Requires manual review by compliance officer.";

        // Act
        SanctionMatch match = SanctionMatch.builder()
                .matchReason(longReason)
                .build();

        // Assert
        assertThat(match.getMatchReason()).isEqualTo(longReason);
        assertThat(match.getMatchReason().length()).isGreaterThan(100);
    }

    @Test
    @DisplayName("Should handle high match score indicating strong match")
    void should_IndicateStrongMatch_When_HighScore() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchScore(95)
                .matchStatus("CONFIRMED")
                .build();

        // Assert
        assertThat(match.getMatchScore()).isGreaterThan(90);
        assertThat(match.getMatchStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("Should handle low match score indicating weak match")
    void should_IndicateWeakMatch_When_LowScore() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .matchScore(15)
                .matchStatus("FALSE_POSITIVE")
                .build();

        // Assert
        assertThat(match.getMatchScore()).isLessThan(30);
        assertThat(match.getMatchStatus()).isEqualTo("FALSE_POSITIVE");
    }

    @Test
    @DisplayName("Should handle customer with national ID")
    void should_HandleCustomerInfo_When_NationalIdProvided() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .customerName("Jane Smith")
                .nationalId("98765432109")
                .build();

        // Assert
        assertThat(match.getCustomerName()).isEqualTo("Jane Smith");
        assertThat(match.getNationalId()).isEqualTo("98765432109");
    }

    @Test
    @DisplayName("Should handle sanctioned entity with entity ID")
    void should_HandleSanctionedEntity_When_EntityIdProvided() {
        // Arrange & Act
        SanctionMatch match = SanctionMatch.builder()
                .sanctionedName("Jane D. Smith")
                .sanctionedEntityId("EU-98765")
                .build();

        // Assert
        assertThat(match.getSanctionedName()).isEqualTo("Jane D. Smith");
        assertThat(match.getSanctionedEntityId()).isEqualTo("EU-98765");
    }
}
