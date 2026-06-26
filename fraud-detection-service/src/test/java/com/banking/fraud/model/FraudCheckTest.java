package com.banking.fraud.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("FraudCheck Entity Tests")
class FraudCheckTest {

    @Test
    @DisplayName("Should build fraud check with all fields")
    void should_BuildFraudCheck_When_AllFieldsProvided() {
        // Arrange
        List<String> reasons = Arrays.asList("High amount", "Velocity check");
        LocalDateTime now = LocalDateTime.now();

        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-123456789012")
                .transferReference("TRF-123")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("50000.00"))
                .riskScore(60)
                .riskLevel(RiskLevel.HIGH)
                .status(FraudCheckStatus.FLAGGED)
                .reasons(reasons)
                .checkedAt(now)
                .reviewedBy("reviewer123")
                .reviewedAt(now)
                .reviewNotes("Suspicious pattern detected")
                .metadata("{\"ip\":\"192.168.1.1\"}")
                .build();

        // Assert
        assertThat(fraudCheck.getCheckId()).isEqualTo("FRD-123456789012");
        assertThat(fraudCheck.getTransferReference()).isEqualTo("TRF-123");
        assertThat(fraudCheck.getAccountNumber()).isEqualTo("ACC-456");
        assertThat(fraudCheck.getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(fraudCheck.getRiskScore()).isEqualTo(60);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.FLAGGED);
        assertThat(fraudCheck.getReasons()).hasSize(2).contains("High amount", "Velocity check");
        assertThat(fraudCheck.getCheckedAt()).isEqualTo(now);
        assertThat(fraudCheck.getReviewedBy()).isEqualTo("reviewer123");
        assertThat(fraudCheck.getReviewedAt()).isEqualTo(now);
        assertThat(fraudCheck.getReviewNotes()).isEqualTo("Suspicious pattern detected");
        assertThat(fraudCheck.getMetadata()).isEqualTo("{\"ip\":\"192.168.1.1\"}");
    }

    @Test
    @DisplayName("Should build fraud check with minimal fields")
    void should_BuildFraudCheck_When_MinimalFieldsProvided() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-MIN")
                .transferReference("TRF-MIN")
                .accountNumber("ACC-MIN")
                .amount(new BigDecimal("1000.00"))
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .build();

        // Assert
        assertThat(fraudCheck.getCheckId()).isEqualTo("FRD-MIN");
        assertThat(fraudCheck.getAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(fraudCheck.getRiskScore()).isZero();
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.PASSED);
        assertThat(fraudCheck.getReviewedBy()).isNull();
        assertThat(fraudCheck.getReviewNotes()).isNull();
    }

    @Test
    @DisplayName("Should initialize empty reasons list by default")
    void should_InitializeEmptyReasonsList_When_ReasonsNotProvided() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-TEST")
                .transferReference("TRF-TEST")
                .accountNumber("ACC-TEST")
                .amount(BigDecimal.TEN)
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .build();

        // Assert
        assertThat(fraudCheck.getReasons()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("Should set checkedAt on prePersist")
    void should_SetCheckedAt_When_PrePersistCalled() {
        // Arrange
        FraudCheck fraudCheck = new FraudCheck();

        // Act
        fraudCheck.onCreate();

        // Assert
        assertThat(fraudCheck.getCheckedAt()).isNotNull();
        assertThat(fraudCheck.getCheckedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should not override checkedAt if already set")
    void should_NotOverrideCheckedAt_When_AlreadySet() {
        // Arrange
        LocalDateTime customTime = LocalDateTime.of(2024, 1, 1, 12, 0);
        FraudCheck fraudCheck = new FraudCheck();
        fraudCheck.setCheckedAt(customTime);

        // Act
        fraudCheck.onCreate();

        // Assert
        assertThat(fraudCheck.getCheckedAt()).isEqualTo(customTime);
    }

    @Test
    @DisplayName("Should handle PASSED status")
    void should_HandlePassedStatus_When_LowRisk() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-PASS")
                .transferReference("TRF-PASS")
                .accountNumber("ACC-PASS")
                .amount(new BigDecimal("100.00"))
                .riskScore(10)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.PASSED);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(fraudCheck.getRiskScore()).isLessThan(26);
    }

    @Test
    @DisplayName("Should handle FLAGGED status for medium risk")
    void should_HandleFlaggedStatus_When_MediumRisk() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-FLAG")
                .transferReference("TRF-FLAG")
                .accountNumber("ACC-FLAG")
                .amount(new BigDecimal("30000.00"))
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .status(FraudCheckStatus.FLAGGED)
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.FLAGGED);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(fraudCheck.getRiskScore()).isBetween(26, 60);
    }

    @Test
    @DisplayName("Should handle FLAGGED status for high risk")
    void should_HandleFlaggedStatus_When_HighRisk() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-HIGH")
                .transferReference("TRF-HIGH")
                .accountNumber("ACC-HIGH")
                .amount(new BigDecimal("75000.00"))
                .riskScore(65)
                .riskLevel(RiskLevel.HIGH)
                .status(FraudCheckStatus.FLAGGED)
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.FLAGGED);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(fraudCheck.getRiskScore()).isBetween(51, 75);
    }

    @Test
    @DisplayName("Should handle BLOCKED status for critical risk")
    void should_HandleBlockedStatus_When_CriticalRisk() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-BLOCK")
                .transferReference("TRF-BLOCK")
                .accountNumber("ACC-BLOCK")
                .amount(new BigDecimal("100000.00"))
                .riskScore(85)
                .riskLevel(RiskLevel.CRITICAL)
                .status(FraudCheckStatus.BLOCKED)
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.BLOCKED);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(fraudCheck.getRiskScore()).isGreaterThanOrEqualTo(76);
    }

    @Test
    @DisplayName("Should handle UNDER_REVIEW status")
    void should_HandleUnderReviewStatus_When_ManualReviewRequired() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-REVIEW")
                .transferReference("TRF-REVIEW")
                .accountNumber("ACC-REVIEW")
                .amount(new BigDecimal("50000.00"))
                .riskScore(55)
                .riskLevel(RiskLevel.HIGH)
                .status(FraudCheckStatus.UNDER_REVIEW)
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.UNDER_REVIEW);
    }

    @Test
    @DisplayName("Should handle CLEARED status after review")
    void should_HandleClearedStatus_When_ReviewedAndCleared() {
        // Act
        LocalDateTime reviewTime = LocalDateTime.now();
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-CLEAR")
                .transferReference("TRF-CLEAR")
                .accountNumber("ACC-CLEAR")
                .amount(new BigDecimal("40000.00"))
                .riskScore(45)
                .riskLevel(RiskLevel.MEDIUM)
                .status(FraudCheckStatus.CLEARED)
                .reviewedBy("manager123")
                .reviewedAt(reviewTime)
                .reviewNotes("Legitimate transaction verified")
                .build();

        // Assert
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.CLEARED);
        assertThat(fraudCheck.getReviewedBy()).isEqualTo("manager123");
        assertThat(fraudCheck.getReviewedAt()).isEqualTo(reviewTime);
        assertThat(fraudCheck.getReviewNotes()).isNotEmpty();
    }

    @Test
    @DisplayName("Should handle multiple reasons")
    void should_HandleMultipleReasons_When_MultipleRulesTriggered() {
        // Arrange
        List<String> reasons = Arrays.asList(
                "Velocity check: 6 transfers in 60 minutes",
                "High amount: 55000 exceeds threshold 50000",
                "Daily limit exceeded: 120000 (limit: 100000)"
        );

        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-MULTI")
                .transferReference("TRF-MULTI")
                .accountNumber("ACC-MULTI")
                .amount(new BigDecimal("55000.00"))
                .riskScore(75)
                .riskLevel(RiskLevel.HIGH)
                .status(FraudCheckStatus.FLAGGED)
                .reasons(reasons)
                .build();

        // Assert
        assertThat(fraudCheck.getReasons()).hasSize(3);
        assertThat(fraudCheck.getReasons()).contains(
                "Velocity check: 6 transfers in 60 minutes",
                "High amount: 55000 exceeds threshold 50000",
                "Daily limit exceeded: 120000 (limit: 100000)"
        );
    }

    @Test
    @DisplayName("Should handle metadata JSON")
    void should_HandleMetadata_When_AdditionalInfoProvided() {
        // Arrange
        String metadata = "{\"ip\":\"192.168.1.100\",\"device\":\"mobile\",\"location\":\"NL\"}";

        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-META")
                .transferReference("TRF-META")
                .accountNumber("ACC-META")
                .amount(new BigDecimal("5000.00"))
                .riskScore(20)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .metadata(metadata)
                .build();

        // Assert
        assertThat(fraudCheck.getMetadata()).isEqualTo(metadata);
        assertThat(fraudCheck.getMetadata()).contains("192.168.1.100", "mobile", "NL");
    }

    @Test
    @DisplayName("Should support BigDecimal precision for amount")
    void should_SupportBigDecimalPrecision_When_AmountHasDecimals() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-PREC")
                .transferReference("TRF-PREC")
                .accountNumber("ACC-PREC")
                .amount(new BigDecimal("12345.67"))
                .riskScore(15)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .build();

        // Assert
        assertThat(fraudCheck.getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
        assertThat(fraudCheck.getAmount().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should handle zero risk score")
    void should_HandleZeroRiskScore_When_NoRulesTriggered() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-ZERO")
                .transferReference("TRF-ZERO")
                .accountNumber("ACC-ZERO")
                .amount(new BigDecimal("500.00"))
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .reasons(new ArrayList<>())
                .build();

        // Assert
        assertThat(fraudCheck.getRiskScore()).isZero();
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.PASSED);
        assertThat(fraudCheck.getReasons()).isEmpty();
    }

    @Test
    @DisplayName("Should handle maximum risk score")
    void should_HandleMaxRiskScore_When_AllRulesTriggered() {
        // Act
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-MAX")
                .transferReference("TRF-MAX")
                .accountNumber("ACC-MAX")
                .amount(new BigDecimal("200000.00"))
                .riskScore(100)
                .riskLevel(RiskLevel.CRITICAL)
                .status(FraudCheckStatus.BLOCKED)
                .reasons(Arrays.asList(
                        "Velocity check triggered",
                        "Amount threshold exceeded",
                        "Daily limit exceeded",
                        "Time-based rule triggered",
                        "Pattern anomaly detected"
                ))
                .build();

        // Assert
        assertThat(fraudCheck.getRiskScore()).isEqualTo(100);
        assertThat(fraudCheck.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(fraudCheck.getStatus()).isEqualTo(FraudCheckStatus.BLOCKED);
        assertThat(fraudCheck.getReasons()).hasSize(5);
    }

    @Test
    @DisplayName("Should be serializable")
    void should_BeSerializable_When_ImplementsSerializable() {
        // Arrange
        FraudCheck fraudCheck = FraudCheck.builder()
                .checkId("FRD-SER")
                .transferReference("TRF-SER")
                .accountNumber("ACC-SER")
                .amount(BigDecimal.TEN)
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .build();

        // Assert
        assertThat(fraudCheck).isInstanceOf(java.io.Serializable.class);
    }
}
