package com.banking.aml.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AmlAlert Entity Tests")
class AmlAlertTest {

    @Test
    @DisplayName("Should build AML alert with all fields")
    void should_BuildAmlAlert_When_AllFieldsProvided() {
        // Arrange & Act
        AmlAlert alert = AmlAlert.builder()
                .alertId("AML-123456")
                .alertType(AlertType.SUSPICIOUS_TRANSACTION)
                .status(AlertStatus.OPEN)
                .accountNumber("ACC-123")
                .customerId("CUST-456")
                .transferReference("TRF-789")
                .amount(new BigDecimal("50000.00"))
                .currency("EUR")
                .riskScore(75)
                .riskLevel(RiskLevel.HIGH)
                .reasons(Arrays.asList("High amount", "Velocity check"))
                .description("Suspicious transaction detected")
                .build();

        // Assert
        assertThat(alert.getAlertId()).isEqualTo("AML-123456");
        assertThat(alert.getAlertType()).isEqualTo(AlertType.SUSPICIOUS_TRANSACTION);
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.getAccountNumber()).isEqualTo("ACC-123");
        assertThat(alert.getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(alert.getRiskScore()).isEqualTo(75);
        assertThat(alert.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(alert.getReasons()).hasSize(2);
    }

    @Test
    @DisplayName("Should generate alert ID on pre-persist")
    void should_GenerateAlertId_When_PrePersistCalled() {
        // Arrange
        AmlAlert alert = new AmlAlert();

        // Act
        alert.prePersist();

        // Assert
        assertThat(alert.getAlertId()).isNotNull();
        assertThat(alert.getAlertId()).startsWith("AML-");
    }

    @Test
    @DisplayName("Should set default status to OPEN on pre-persist")
    void should_SetDefaultStatus_When_PrePersistCalled() {
        // Arrange
        AmlAlert alert = new AmlAlert();

        // Act
        alert.prePersist();

        // Assert
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    @DisplayName("Should calculate risk level from score on pre-persist")
    void should_CalculateRiskLevel_When_PrePersistCalled() {
        // Arrange
        AmlAlert alert = new AmlAlert();
        alert.setRiskScore(85);

        // Act
        alert.prePersist();

        // Assert
        assertThat(alert.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    @DisplayName("Should update risk level when risk score changes")
    void should_UpdateRiskLevel_When_ScoreChanges() {
        // Arrange
        AmlAlert alert = AmlAlert.builder()
                .riskScore(30)
                .riskLevel(RiskLevel.MEDIUM)
                .build();

        // Act
        alert.setRiskScore(70);
        alert.updateRiskLevel();

        // Assert
        assertThat(alert.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    @DisplayName("Should add reason to existing reasons list")
    void should_AddReason_When_MethodCalled() {
        // Arrange
        AmlAlert alert = AmlAlert.builder()
                .reasons(Arrays.asList("Initial reason"))
                .build();

        // Act
        alert.addReason("New reason");

        // Assert
        assertThat(alert.getReasons()).hasSize(2);
        assertThat(alert.getReasons()).contains("Initial reason", "New reason");
    }

    @Test
    @DisplayName("Should initialize reasons list if null when adding reason")
    void should_InitializeReasons_When_AddingToNullList() {
        // Arrange
        AmlAlert alert = AmlAlert.builder()
                .reasons(null)
                .build();

        // Act
        alert.addReason("First reason");

        // Assert
        assertThat(alert.getReasons()).isNotNull();
        assertThat(alert.getReasons()).hasSize(1);
        assertThat(alert.getReasons()).contains("First reason");
    }

    @Test
    @DisplayName("Should handle BigDecimal amount precision")
    void should_HandleBigDecimalPrecision_When_AmountSet() {
        // Arrange & Act
        AmlAlert alert = AmlAlert.builder()
                .amount(new BigDecimal("12345.67"))
                .build();

        // Assert
        assertThat(alert.getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
    }

    @Test
    @DisplayName("Should handle all alert types")
    void should_HandleAllAlertTypes_When_Set() {
        assertThat(AlertType.SUSPICIOUS_TRANSACTION).isNotNull();
        assertThat(AlertType.HIGH_RISK_CUSTOMER).isNotNull();
        assertThat(AlertType.SANCTION_MATCH).isNotNull();
        assertThat(AlertType.UNUSUAL_PATTERN).isNotNull();
    }

    @Test
    @DisplayName("Should handle all alert statuses")
    void should_HandleAllAlertStatuses_When_Set() {
        assertThat(AlertStatus.OPEN).isNotNull();
        assertThat(AlertStatus.UNDER_INVESTIGATION).isNotNull();
        assertThat(AlertStatus.ESCALATED).isNotNull();
        assertThat(AlertStatus.CLOSED).isNotNull();
        assertThat(AlertStatus.FALSE_POSITIVE).isNotNull();
    }

    @Test
    @DisplayName("Should handle review information")
    void should_HandleReviewInfo_When_AlertReviewed() {
        // Arrange
        LocalDateTime reviewTime = LocalDateTime.now();

        // Act
        AmlAlert alert = AmlAlert.builder()
                .reviewedBy("reviewer@bank.com")
                .reviewedAt(reviewTime)
                .notes("Reviewed and escalated")
                .build();

        // Assert
        assertThat(alert.getReviewedBy()).isEqualTo("reviewer@bank.com");
        assertThat(alert.getReviewedAt()).isEqualTo(reviewTime);
        assertThat(alert.getNotes()).isEqualTo("Reviewed and escalated");
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange & Act
        AmlAlert alert = AmlAlert.builder()
                .alertType(AlertType.SUSPICIOUS_TRANSACTION)
                .status(AlertStatus.OPEN)
                .accountNumber("ACC-123")
                .riskScore(50)
                .build();

        // Assert
        assertThat(alert.getCustomerId()).isNull();
        assertThat(alert.getTransferReference()).isNull();
        assertThat(alert.getAmount()).isNull();
        assertThat(alert.getDescription()).isNull();
        assertThat(alert.getAdditionalData()).isNull();
        assertThat(alert.getReviewedBy()).isNull();
        assertThat(alert.getReviewedAt()).isNull();
        assertThat(alert.getNotes()).isNull();
    }

    @Test
    @DisplayName("Should handle additional data as JSON or text")
    void should_HandleAdditionalData_When_Set() {
        // Arrange & Act
        AmlAlert alert = AmlAlert.builder()
                .additionalData("{\"ip\":\"192.168.1.1\",\"device\":\"mobile\"}")
                .build();

        // Assert
        assertThat(alert.getAdditionalData()).contains("ip");
        assertThat(alert.getAdditionalData()).contains("192.168.1.1");
    }
}
