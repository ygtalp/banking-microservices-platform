package com.banking.aml.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TransactionMonitoring Entity Tests")
class TransactionMonitoringTest {

    @Test
    @DisplayName("Should build transaction monitoring with all fields")
    void should_BuildTransactionMonitoring_When_AllFieldsProvided() {
        // Arrange & Act
        LocalDateTime txnDate = LocalDateTime.now();
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .monitoringId("TXM-123456789012")
                .accountNumber("ACC-123")
                .transferReference("TRF-456")
                .amount(new BigDecimal("25000.00"))
                .currency("EUR")
                .transactionDate(txnDate)
                .riskScore(45)
                .triggeredRules("RULE-001,RULE-003,RULE-005")
                .flagged(true)
                .alertId("AML-789")
                .build();

        // Assert
        assertThat(monitoring.getMonitoringId()).isEqualTo("TXM-123456789012");
        assertThat(monitoring.getAccountNumber()).isEqualTo("ACC-123");
        assertThat(monitoring.getTransferReference()).isEqualTo("TRF-456");
        assertThat(monitoring.getAmount()).isEqualByComparingTo(new BigDecimal("25000.00"));
        assertThat(monitoring.getCurrency()).isEqualTo("EUR");
        assertThat(monitoring.getTransactionDate()).isEqualTo(txnDate);
        assertThat(monitoring.getRiskScore()).isEqualTo(45);
        assertThat(monitoring.getTriggeredRules()).isEqualTo("RULE-001,RULE-003,RULE-005");
        assertThat(monitoring.getFlagged()).isTrue();
        assertThat(monitoring.getAlertId()).isEqualTo("AML-789");
    }

    @Test
    @DisplayName("Should generate monitoring ID on pre-persist")
    void should_GenerateMonitoringId_When_PrePersistCalled() {
        // Arrange
        TransactionMonitoring monitoring = new TransactionMonitoring();

        // Act
        monitoring.prePersist();

        // Assert
        assertThat(monitoring.getMonitoringId()).isNotNull();
        assertThat(monitoring.getMonitoringId()).startsWith("TXM-");
    }

    @Test
    @DisplayName("Should set default flagged to false on pre-persist")
    void should_SetDefaultFlagged_When_PrePersistCalled() {
        // Arrange
        TransactionMonitoring monitoring = new TransactionMonitoring();

        // Act
        monitoring.prePersist();

        // Assert
        assertThat(monitoring.getFlagged()).isFalse();
    }

    @Test
    @DisplayName("Should not override existing monitoring ID on pre-persist")
    void should_KeepExistingMonitoringId_When_PrePersistCalled() {
        // Arrange
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .monitoringId("TXM-CUSTOM-12345")
                .build();

        // Act
        monitoring.prePersist();

        // Assert
        assertThat(monitoring.getMonitoringId()).isEqualTo("TXM-CUSTOM-12345");
    }

    @Test
    @DisplayName("Should not override existing flagged status on pre-persist")
    void should_KeepExistingFlagged_When_PrePersistCalled() {
        // Arrange
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .flagged(true)
                .build();

        // Act
        monitoring.prePersist();

        // Assert
        assertThat(monitoring.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should handle BigDecimal amount precision")
    void should_HandleBigDecimalPrecision_When_AmountSet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .amount(new BigDecimal("12345.67"))
                .build();

        // Assert
        assertThat(monitoring.getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
    }

    @Test
    @DisplayName("Should handle large amount")
    void should_HandleLargeAmount_When_Set() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .amount(new BigDecimal("999999.99"))
                .build();

        // Assert
        assertThat(monitoring.getAmount()).isEqualByComparingTo(new BigDecimal("999999.99"));
    }

    @Test
    @DisplayName("Should handle small amount")
    void should_HandleSmallAmount_When_Set() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .amount(new BigDecimal("0.01"))
                .build();

        // Assert
        assertThat(monitoring.getAmount()).isEqualByComparingTo(new BigDecimal("0.01"));
    }

    @Test
    @DisplayName("Should handle EUR currency")
    void should_HandleEUR_When_CurrencySet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .currency("EUR")
                .build();

        // Assert
        assertThat(monitoring.getCurrency()).isEqualTo("EUR");
    }

    @Test
    @DisplayName("Should handle USD currency")
    void should_HandleUSD_When_CurrencySet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .currency("USD")
                .build();

        // Assert
        assertThat(monitoring.getCurrency()).isEqualTo("USD");
    }

    @Test
    @DisplayName("Should handle TRY currency")
    void should_HandleTRY_When_CurrencySet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .currency("TRY")
                .build();

        // Assert
        assertThat(monitoring.getCurrency()).isEqualTo("TRY");
    }

    @Test
    @DisplayName("Should handle GBP currency")
    void should_HandleGBP_When_CurrencySet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .currency("GBP")
                .build();

        // Assert
        assertThat(monitoring.getCurrency()).isEqualTo("GBP");
    }

    @Test
    @DisplayName("Should handle low risk score")
    void should_HandleLowRiskScore_When_Set() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .riskScore(10)
                .flagged(false)
                .build();

        // Assert
        assertThat(monitoring.getRiskScore()).isEqualTo(10);
        assertThat(monitoring.getFlagged()).isFalse();
    }

    @Test
    @DisplayName("Should handle medium risk score")
    void should_HandleMediumRiskScore_When_Set() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .riskScore(50)
                .flagged(true)
                .build();

        // Assert
        assertThat(monitoring.getRiskScore()).isEqualTo(50);
        assertThat(monitoring.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should handle high risk score")
    void should_HandleHighRiskScore_When_Set() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .riskScore(85)
                .flagged(true)
                .build();

        // Assert
        assertThat(monitoring.getRiskScore()).isEqualTo(85);
        assertThat(monitoring.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should handle single triggered rule")
    void should_HandleSingleRule_When_OneRuleTriggered() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .triggeredRules("RULE-VEL-001")
                .build();

        // Assert
        assertThat(monitoring.getTriggeredRules()).isEqualTo("RULE-VEL-001");
    }

    @Test
    @DisplayName("Should handle multiple triggered rules")
    void should_HandleMultipleRules_When_SeveralRulesTriggered() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .triggeredRules("RULE-VEL-001,RULE-AMT-002,RULE-DLY-003,RULE-TIM-004")
                .build();

        // Assert
        assertThat(monitoring.getTriggeredRules()).contains("RULE-VEL-001");
        assertThat(monitoring.getTriggeredRules()).contains("RULE-AMT-002");
        assertThat(monitoring.getTriggeredRules()).contains("RULE-DLY-003");
        assertThat(monitoring.getTriggeredRules()).contains("RULE-TIM-004");
    }

    @Test
    @DisplayName("Should handle alert ID linkage")
    void should_LinkToAlert_When_AlertIdSet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .alertId("AML-987654321098")
                .flagged(true)
                .build();

        // Assert
        assertThat(monitoring.getAlertId()).isEqualTo("AML-987654321098");
        assertThat(monitoring.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should handle transaction date in past")
    void should_HandlePastDate_When_TransactionOccurred() {
        // Arrange
        LocalDateTime pastDate = LocalDateTime.now().minusDays(5);

        // Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .transactionDate(pastDate)
                .build();

        // Assert
        assertThat(monitoring.getTransactionDate()).isBefore(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should handle transaction date as current")
    void should_HandleCurrentDate_When_RealtimeTransaction() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();

        // Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .transactionDate(now)
                .build();

        // Assert
        assertThat(monitoring.getTransactionDate()).isEqualToIgnoringSeconds(now);
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .accountNumber("ACC-123")
                .transferReference("TRF-456")
                .amount(new BigDecimal("1000.00"))
                .currency("EUR")
                .transactionDate(LocalDateTime.now())
                .riskScore(20)
                .build();

        // Assert
        assertThat(monitoring.getTriggeredRules()).isNull();
        assertThat(monitoring.getAlertId()).isNull();
    }

    @Test
    @DisplayName("Should handle unflagged transaction with low risk")
    void should_NotFlag_When_LowRisk() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .riskScore(15)
                .flagged(false)
                .build();

        // Assert
        assertThat(monitoring.getRiskScore()).isLessThan(30);
        assertThat(monitoring.getFlagged()).isFalse();
    }

    @Test
    @DisplayName("Should handle flagged transaction with high risk")
    void should_Flag_When_HighRisk() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .riskScore(75)
                .flagged(true)
                .alertId("AML-123456")
                .build();

        // Assert
        assertThat(monitoring.getRiskScore()).isGreaterThan(70);
        assertThat(monitoring.getFlagged()).isTrue();
        assertThat(monitoring.getAlertId()).isNotNull();
    }

    @Test
    @DisplayName("Should handle account number reference")
    void should_TrackAccount_When_TransactionMonitored() {
        // Arrange & Act
        TransactionMonitoring monitoring = TransactionMonitoring.builder()
                .accountNumber("ACC-987654")
                .transferReference("TRF-123456")
                .build();

        // Assert
        assertThat(monitoring.getAccountNumber()).isEqualTo("ACC-987654");
        assertThat(monitoring.getTransferReference()).isEqualTo("TRF-123456");
    }
}
