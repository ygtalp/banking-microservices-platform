package com.banking.fraud.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RiskScore Entity Tests")
class RiskScoreTest {

    @Test
    @DisplayName("Should build risk score with all fields")
    void should_BuildRiskScore_When_AllFieldsProvided() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();

        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-123")
                .currentScore(45)
                .riskLevel(RiskLevel.MEDIUM)
                .totalChecks(100L)
                .flaggedCount(10L)
                .blockedCount(2L)
                .lastCheckAt(now)
                .lastIncidentAt(now)
                .updatedAt(now)
                .build();

        // Assert
        assertThat(riskScore.getAccountNumber()).isEqualTo("ACC-123");
        assertThat(riskScore.getCurrentScore()).isEqualTo(45);
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(riskScore.getTotalChecks()).isEqualTo(100L);
        assertThat(riskScore.getFlaggedCount()).isEqualTo(10L);
        assertThat(riskScore.getBlockedCount()).isEqualTo(2L);
        assertThat(riskScore.getLastCheckAt()).isEqualTo(now);
        assertThat(riskScore.getLastIncidentAt()).isEqualTo(now);
        assertThat(riskScore.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("Should initialize with default values")
    void should_InitializeDefaults_When_MinimalFieldsProvided() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-MIN")
                .build();

        // Assert
        assertThat(riskScore.getAccountNumber()).isEqualTo("ACC-MIN");
        assertThat(riskScore.getCurrentScore()).isZero();
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(riskScore.getTotalChecks()).isZero();
        assertThat(riskScore.getFlaggedCount()).isZero();
        assertThat(riskScore.getBlockedCount()).isZero();
    }

    @Test
    @DisplayName("Should update to LOW risk level when score 0-25")
    void should_UpdateToLowRisk_When_ScoreBelow26() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(20);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(riskScore.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should update to MEDIUM risk level when score 26-50")
    void should_UpdateToMediumRisk_When_ScoreBetween26And50() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(35);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.MEDIUM);
    }

    @Test
    @DisplayName("Should update to HIGH risk level when score 51-75")
    void should_UpdateToHighRisk_When_ScoreBetween51And75() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(60);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    @DisplayName("Should update to CRITICAL risk level when score 76+")
    void should_UpdateToCriticalRisk_When_ScoreAbove75() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(85);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    @DisplayName("Should set updatedAt on prePersist")
    void should_SetUpdatedAt_When_PrePersistCalled() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setAccountNumber("ACC-PERSIST");

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getUpdatedAt()).isNotNull();
        assertThat(riskScore.getUpdatedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should handle boundary score 26 as MEDIUM")
    void should_BemediumRisk_When_ScoreExactly26() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(26);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.MEDIUM);
    }

    @Test
    @DisplayName("Should handle boundary score 51 as HIGH")
    void should_BeHighRisk_When_ScoreExactly51() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(51);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    @DisplayName("Should handle boundary score 76 as CRITICAL")
    void should_BeCriticalRisk_When_ScoreExactly76() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(76);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    @DisplayName("Should handle zero score")
    void should_BeLowRisk_When_ScoreZero() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(0);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getCurrentScore()).isZero();
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.LOW);
    }

    @Test
    @DisplayName("Should handle maximum score")
    void should_BeCriticalRisk_When_ScoreMaximum() {
        // Arrange
        RiskScore riskScore = new RiskScore();
        riskScore.setCurrentScore(100);

        // Act
        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getCurrentScore()).isEqualTo(100);
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    @DisplayName("Should track total checks count")
    void should_TrackTotalChecks_When_ChecksPerformed() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-TOTAL")
                .totalChecks(50L)
                .build();

        // Assert
        assertThat(riskScore.getTotalChecks()).isEqualTo(50L);
    }

    @Test
    @DisplayName("Should track flagged count")
    void should_TrackFlaggedCount_When_TransactionsFlagged() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-FLAG")
                .totalChecks(100L)
                .flaggedCount(15L)
                .build();

        // Assert
        assertThat(riskScore.getFlaggedCount()).isEqualTo(15L);
        assertThat(riskScore.getFlaggedCount()).isLessThan(riskScore.getTotalChecks());
    }

    @Test
    @DisplayName("Should track blocked count")
    void should_TrackBlockedCount_When_TransactionsBlocked() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-BLOCK")
                .totalChecks(100L)
                .flaggedCount(15L)
                .blockedCount(3L)
                .build();

        // Assert
        assertThat(riskScore.getBlockedCount()).isEqualTo(3L);
        assertThat(riskScore.getBlockedCount()).isLessThan(riskScore.getFlaggedCount());
    }

    @Test
    @DisplayName("Should track last check timestamp")
    void should_TrackLastCheckAt_When_CheckPerformed() {
        // Arrange
        LocalDateTime lastCheck = LocalDateTime.of(2024, 1, 15, 10, 30);

        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-LAST")
                .lastCheckAt(lastCheck)
                .build();

        // Assert
        assertThat(riskScore.getLastCheckAt()).isEqualTo(lastCheck);
    }

    @Test
    @DisplayName("Should track last incident timestamp")
    void should_TrackLastIncidentAt_When_IncidentOccurs() {
        // Arrange
        LocalDateTime lastIncident = LocalDateTime.of(2024, 1, 15, 14, 45);

        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-INC")
                .lastIncidentAt(lastIncident)
                .build();

        // Assert
        assertThat(riskScore.getLastIncidentAt()).isEqualTo(lastIncident);
    }

    @Test
    @DisplayName("Should handle account with no incidents")
    void should_HandleNoIncidents_When_CleanHistory() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-CLEAN")
                .totalChecks(50L)
                .flaggedCount(0L)
                .blockedCount(0L)
                .currentScore(0)
                .build();

        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getFlaggedCount()).isZero();
        assertThat(riskScore.getBlockedCount()).isZero();
        assertThat(riskScore.getCurrentScore()).isZero();
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(riskScore.getLastIncidentAt()).isNull();
    }

    @Test
    @DisplayName("Should handle high incident rate")
    void should_ReflectHighRisk_When_HighIncidentRate() {
        // Act
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-HIGH")
                .currentScore(80)
                .totalChecks(100L)
                .flaggedCount(40L)
                .blockedCount(10L)
                .build();

        riskScore.onUpdate();

        // Assert
        assertThat(riskScore.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(riskScore.getFlaggedCount()).isGreaterThan(riskScore.getTotalChecks() / 3);
    }

    @Test
    @DisplayName("Should be serializable")
    void should_BeSerializable_When_ImplementsSerializable() {
        // Arrange
        RiskScore riskScore = RiskScore.builder()
                .accountNumber("ACC-SER")
                .build();

        // Assert
        assertThat(riskScore).isInstanceOf(java.io.Serializable.class);
    }
}
