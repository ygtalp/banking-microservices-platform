package com.banking.aml.repository;

import com.banking.aml.model.TransactionMonitoring;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("TransactionMonitoringRepository Database Tests")
class TransactionMonitoringRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("txn_monitoring_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private TransactionMonitoringRepository transactionMonitoringRepository;

    private TransactionMonitoring txn1;
    private TransactionMonitoring txn2;
    private TransactionMonitoring txn3;

    @BeforeEach
    void setUp() {
        transactionMonitoringRepository.deleteAll();

        txn1 = TransactionMonitoring.builder()
                .monitoringId("TXM-001")
                .accountNumber("ACC-123")
                .transferReference("TRF-456")
                .amount(new BigDecimal("25000.00"))
                .currency("EUR")
                .transactionDate(LocalDateTime.now().minusHours(2))
                .riskScore(45)
                .triggeredRules("RULE-001,RULE-003")
                .flagged(true)
                .alertId("AML-789")
                .build();

        txn2 = TransactionMonitoring.builder()
                .monitoringId("TXM-002")
                .accountNumber("ACC-456")
                .transferReference("TRF-789")
                .amount(new BigDecimal("75000.00"))
                .currency("EUR")
                .transactionDate(LocalDateTime.now().minusHours(1))
                .riskScore(85)
                .triggeredRules("RULE-001,RULE-002,RULE-005")
                .flagged(true)
                .build();

        txn3 = TransactionMonitoring.builder()
                .monitoringId("TXM-003")
                .accountNumber("ACC-123")
                .transferReference("TRF-101")
                .amount(new BigDecimal("5000.00"))
                .currency("EUR")
                .transactionDate(LocalDateTime.now().minusMinutes(30))
                .riskScore(15)
                .triggeredRules(null)
                .flagged(false)
                .build();

        transactionMonitoringRepository.saveAll(Arrays.asList(txn1, txn2, txn3));
    }

    @Test
    @DisplayName("Should save transaction monitoring successfully")
    void should_SaveMonitoring_When_ValidEntity() {
        // Arrange
        TransactionMonitoring newTxn = TransactionMonitoring.builder()
                .monitoringId("TXM-NEW")
                .accountNumber("ACC-NEW")
                .transferReference("TRF-NEW")
                .amount(new BigDecimal("10000.00"))
                .currency("USD")
                .transactionDate(LocalDateTime.now())
                .riskScore(30)
                .flagged(false)
                .build();

        // Act
        TransactionMonitoring saved = transactionMonitoringRepository.save(newTxn);

        // Assert
        assertThat(saved.getMonitoringId()).isEqualTo("TXM-NEW");
        assertThat(saved.getCurrency()).isEqualTo("USD");
    }

    @Test
    @DisplayName("Should find transactions by account number ordered by date")
    void should_FindTransactions_When_AccountNumberProvided() {
        // Act
        List<TransactionMonitoring> transactions =
                transactionMonitoringRepository.findByAccountNumberOrderByTransactionDateDesc("ACC-123");

        // Assert
        assertThat(transactions).hasSize(2); // txn1 and txn3
        assertThat(transactions).extracting("accountNumber").containsOnly("ACC-123");
        // Should be ordered by date descending (most recent first)
        assertThat(transactions.get(0).getTransactionDate())
                .isAfter(transactions.get(1).getTransactionDate());
    }

    @Test
    @DisplayName("Should find transaction by transfer reference")
    void should_FindTransaction_When_TransferReferenceProvided() {
        // Act
        Optional<TransactionMonitoring> found =
                transactionMonitoringRepository.findByTransferReference("TRF-456");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getTransferReference()).isEqualTo("TRF-456");
    }

    @Test
    @DisplayName("Should return empty when transfer reference not found")
    void should_ReturnEmpty_When_TransferReferenceNotFound() {
        // Act
        Optional<TransactionMonitoring> found =
                transactionMonitoringRepository.findByTransferReference("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find flagged transactions ordered by risk score")
    void should_FindFlaggedTransactions_When_FlaggedTrue() {
        // Act
        List<TransactionMonitoring> flagged =
                transactionMonitoringRepository.findByFlaggedTrueOrderByRiskScoreDesc();

        // Assert
        assertThat(flagged).hasSize(2); // txn1 and txn2
        assertThat(flagged).extracting("flagged").containsOnly(true);
        // Should be ordered by risk score descending
        assertThat(flagged.get(0).getRiskScore())
                .isGreaterThanOrEqualTo(flagged.get(1).getRiskScore());
    }

    @Test
    @DisplayName("Should find transactions by account and date range")
    void should_FindTransactions_When_AccountAndDateRangeProvided() {
        // Arrange
        LocalDateTime start = LocalDateTime.now().minusHours(3);
        LocalDateTime end = LocalDateTime.now();

        // Act
        List<TransactionMonitoring> transactions =
                transactionMonitoringRepository.findByAccountAndDateRange("ACC-123", start, end);

        // Assert
        assertThat(transactions).hasSize(2); // txn1 and txn3
        assertThat(transactions).allMatch(txn ->
                txn.getTransactionDate().isAfter(start) && txn.getTransactionDate().isBefore(end)
        );
    }

    @Test
    @DisplayName("Should count recent transactions for velocity check")
    void should_CountRecentTransactions_When_SinceProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        Long count = transactionMonitoringRepository.countRecentTransactions("ACC-123", since);

        // Assert
        assertThat(count).isEqualTo(2); // txn1 and txn3
    }

    @Test
    @DisplayName("Should sum recent amounts for daily limit check")
    void should_SumRecentAmounts_When_SinceAndCurrencyProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        BigDecimal sum = transactionMonitoringRepository.sumRecentAmounts("ACC-123", since, "EUR");

        // Assert
        assertThat(sum).isEqualByComparingTo(new BigDecimal("30000.00")); // 25000 + 5000
    }

    @Test
    @DisplayName("Should return zero when no transactions in period")
    void should_ReturnZero_When_NoTransactionsInPeriod() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().plusHours(1); // Future time

        // Act
        BigDecimal sum = transactionMonitoringRepository.sumRecentAmounts("ACC-123", since, "EUR");

        // Assert
        assertThat(sum).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should find high risk unalerted transactions")
    void should_FindHighRiskUnalerted_When_MinScoreProvided() {
        // Act
        List<TransactionMonitoring> highRisk =
                transactionMonitoringRepository.findHighRiskUnalerted(50);

        // Assert
        assertThat(highRisk).hasSize(1); // Only txn2 (score 85, flagged, no alert)
        assertThat(highRisk.get(0).getRiskScore()).isGreaterThanOrEqualTo(50);
        assertThat(highRisk.get(0).getFlagged()).isTrue();
        assertThat(highRisk.get(0).getAlertId()).isNull();
    }

    @Test
    @DisplayName("Should update transaction monitoring successfully")
    void should_UpdateMonitoring_When_Modified() {
        // Arrange
        TransactionMonitoring txn = transactionMonitoringRepository.findById("TXM-002").orElseThrow();
        txn.setAlertId("AML-NEW-ALERT");
        txn.setFlagged(true);

        // Act
        transactionMonitoringRepository.save(txn);
        TransactionMonitoring updated = transactionMonitoringRepository.findById("TXM-002").orElseThrow();

        // Assert
        assertThat(updated.getAlertId()).isEqualTo("AML-NEW-ALERT");
        assertThat(updated.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should delete transaction monitoring successfully")
    void should_DeleteMonitoring_When_Requested() {
        // Arrange
        TransactionMonitoring txn = transactionMonitoringRepository.findById("TXM-001").orElseThrow();

        // Act
        transactionMonitoringRepository.delete(txn);
        Optional<TransactionMonitoring> found = transactionMonitoringRepository.findById("TXM-001");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all transaction monitorings")
    void should_CountAllMonitorings_When_Called() {
        // Act
        long count = transactionMonitoringRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all transaction monitorings")
    void should_FindAllMonitorings_When_Called() {
        // Act
        List<TransactionMonitoring> all = transactionMonitoringRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle transactions with different currencies")
    void should_HandleDifferentCurrencies_When_Queried() {
        // Arrange
        TransactionMonitoring usdTxn = TransactionMonitoring.builder()
                .monitoringId("TXM-USD")
                .accountNumber("ACC-123")
                .transferReference("TRF-USD")
                .amount(new BigDecimal("10000.00"))
                .currency("USD")
                .transactionDate(LocalDateTime.now())
                .riskScore(20)
                .flagged(false)
                .build();
        transactionMonitoringRepository.save(usdTxn);

        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        BigDecimal eurSum = transactionMonitoringRepository.sumRecentAmounts("ACC-123", since, "EUR");
        BigDecimal usdSum = transactionMonitoringRepository.sumRecentAmounts("ACC-123", since, "USD");

        // Assert
        assertThat(eurSum).isEqualByComparingTo(new BigDecimal("30000.00"));
        assertThat(usdSum).isEqualByComparingTo(new BigDecimal("10000.00"));
    }

    @Test
    @DisplayName("Should handle transactions without triggered rules")
    void should_HandleNullTriggeredRules_When_Saved() {
        // Act
        TransactionMonitoring txn = transactionMonitoringRepository.findById("TXM-003").orElseThrow();

        // Assert
        assertThat(txn.getTriggeredRules()).isNull();
        assertThat(txn.getFlagged()).isFalse();
    }

    @Test
    @DisplayName("Should handle transactions with multiple triggered rules")
    void should_HandleMultipleTriggeredRules_When_Saved() {
        // Act
        TransactionMonitoring txn = transactionMonitoringRepository.findById("TXM-002").orElseThrow();

        // Assert
        assertThat(txn.getTriggeredRules()).contains("RULE-001");
        assertThat(txn.getTriggeredRules()).contains("RULE-002");
        assertThat(txn.getTriggeredRules()).contains("RULE-005");
    }

    @Test
    @DisplayName("Should count transactions in different time windows")
    void should_CountCorrectly_When_DifferentTimeWindows() {
        // Act
        Long last3Hours = transactionMonitoringRepository.countRecentTransactions(
                "ACC-123", LocalDateTime.now().minusHours(3));
        Long last1Hour = transactionMonitoringRepository.countRecentTransactions(
                "ACC-123", LocalDateTime.now().minusHours(1));

        // Assert
        assertThat(last3Hours).isEqualTo(2); // txn1 and txn3
        assertThat(last1Hour).isEqualTo(1);  // Only txn3
    }

    @Test
    @DisplayName("Should find high risk with different thresholds")
    void should_FindHighRisk_When_DifferentThresholds() {
        // Act
        List<TransactionMonitoring> above50 = transactionMonitoringRepository.findHighRiskUnalerted(50);
        List<TransactionMonitoring> above90 = transactionMonitoringRepository.findHighRiskUnalerted(90);

        // Assert
        assertThat(above50).hasSize(1); // txn2 (score 85)
        assertThat(above90).isEmpty();  // No transactions above 90
    }

    @Test
    @DisplayName("Should handle BigDecimal precision in amounts")
    void should_HandleBigDecimalPrecision_When_Summing() {
        // Arrange
        TransactionMonitoring preciseTxn = TransactionMonitoring.builder()
                .monitoringId("TXM-PRECISE")
                .accountNumber("ACC-123")
                .transferReference("TRF-PRECISE")
                .amount(new BigDecimal("1234.56"))
                .currency("EUR")
                .transactionDate(LocalDateTime.now())
                .riskScore(10)
                .flagged(false)
                .build();
        transactionMonitoringRepository.save(preciseTxn);

        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        BigDecimal sum = transactionMonitoringRepository.sumRecentAmounts("ACC-123", since, "EUR");

        // Assert
        assertThat(sum).isEqualByComparingTo(new BigDecimal("31234.56")); // 30000.00 + 1234.56
    }

    @Test
    @DisplayName("Should handle transactions with alert ID linkage")
    void should_HandleAlertIdLinkage_When_Saved() {
        // Act
        TransactionMonitoring txn = transactionMonitoringRepository.findById("TXM-001").orElseThrow();

        // Assert
        assertThat(txn.getAlertId()).isEqualTo("AML-789");
        assertThat(txn.getFlagged()).isTrue();
    }

    @Test
    @DisplayName("Should order flagged transactions by risk score descending")
    void should_OrderByRiskScoreDesc_When_FindingFlagged() {
        // Act
        List<TransactionMonitoring> flagged =
                transactionMonitoringRepository.findByFlaggedTrueOrderByRiskScoreDesc();

        // Assert
        assertThat(flagged).hasSize(2);
        assertThat(flagged.get(0).getRiskScore()).isEqualTo(85); // txn2
        assertThat(flagged.get(1).getRiskScore()).isEqualTo(45); // txn1
    }
}
