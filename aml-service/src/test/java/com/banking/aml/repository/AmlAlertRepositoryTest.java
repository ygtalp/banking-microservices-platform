package com.banking.aml.repository;

import com.banking.aml.model.AmlAlert;
import com.banking.aml.model.AlertStatus;
import com.banking.aml.model.AlertType;
import com.banking.aml.model.RiskLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
@DisplayName("AmlAlertRepository Database Tests")
class AmlAlertRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("aml_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private AmlAlertRepository amlAlertRepository;

    private AmlAlert alert1;
    private AmlAlert alert2;
    private AmlAlert alert3;

    @BeforeEach
    void setUp() {
        amlAlertRepository.deleteAll();

        alert1 = AmlAlert.builder()
                .alertId("AML-001")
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
                .description("Suspicious high-value transfer")
                .build();

        alert2 = AmlAlert.builder()
                .alertId("AML-002")
                .alertType(AlertType.HIGH_RISK_CUSTOMER)
                .status(AlertStatus.UNDER_REVIEW)
                .accountNumber("ACC-456")
                .customerId("CUST-789")
                .riskScore(85)
                .riskLevel(RiskLevel.CRITICAL)
                .reasons(Arrays.asList("PEP match", "Sanctioned country"))
                .description("High-risk customer alert")
                .build();

        alert3 = AmlAlert.builder()
                .alertId("AML-003")
                .alertType(AlertType.UNUSUAL_PATTERN)
                .status(AlertStatus.CLOSED)
                .accountNumber("ACC-123")
                .customerId("CUST-456")
                .riskScore(25)
                .riskLevel(RiskLevel.LOW)
                .reasons(Arrays.asList("False positive"))
                .description("Pattern alert - cleared")
                .build();

        amlAlertRepository.saveAll(Arrays.asList(alert1, alert2, alert3));
    }

    @Test
    @DisplayName("Should save AML alert successfully")
    void should_SaveAlert_When_ValidEntity() {
        // Arrange
        AmlAlert newAlert = AmlAlert.builder()
                .alertId("AML-NEW")
                .alertType(AlertType.SANCTION_MATCH)
                .status(AlertStatus.OPEN)
                .accountNumber("ACC-NEW")
                .riskScore(60)
                .riskLevel(RiskLevel.HIGH)
                .build();

        // Act
        AmlAlert saved = amlAlertRepository.save(newAlert);

        // Assert
        assertThat(saved.getAlertId()).isEqualTo("AML-NEW");
        assertThat(saved.getAlertType()).isEqualTo(AlertType.SANCTION_MATCH);
    }

    @Test
    @DisplayName("Should find alerts by account number ordered by created date")
    void should_FindAlerts_When_AccountNumberProvided() {
        // Act
        List<AmlAlert> alerts = amlAlertRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-123");

        // Assert
        assertThat(alerts).hasSize(2); // alert1 and alert3
        assertThat(alerts).extracting("accountNumber").containsOnly("ACC-123");
    }

    @Test
    @DisplayName("Should find alerts by account number with pagination")
    void should_FindAlertsPaged_When_AccountNumberProvided() {
        // Act
        Page<AmlAlert> page = amlAlertRepository.findByAccountNumber("ACC-123", PageRequest.of(0, 10));

        // Assert
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should find alerts by status ordered by created date")
    void should_FindAlerts_When_StatusProvided() {
        // Act
        List<AmlAlert> openAlerts = amlAlertRepository.findByStatusOrderByCreatedAtDesc(AlertStatus.OPEN);

        // Assert
        assertThat(openAlerts).hasSize(1);
        assertThat(openAlerts.get(0).getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    @DisplayName("Should find alerts by status with pagination")
    void should_FindAlertsPaged_When_StatusProvided() {
        // Act
        Page<AmlAlert> page = amlAlertRepository.findByStatus(AlertStatus.OPEN, PageRequest.of(0, 10));

        // Assert
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should find alerts by risk level ordered by created date")
    void should_FindAlerts_When_RiskLevelProvided() {
        // Act
        List<AmlAlert> highRiskAlerts = amlAlertRepository.findByRiskLevelOrderByCreatedAtDesc(RiskLevel.HIGH);

        // Assert
        assertThat(highRiskAlerts).hasSize(1);
        assertThat(highRiskAlerts.get(0).getRiskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    @DisplayName("Should find alerts by customer ID ordered by created date")
    void should_FindAlerts_When_CustomerIdProvided() {
        // Act
        List<AmlAlert> customerAlerts = amlAlertRepository.findByCustomerIdOrderByCreatedAtDesc("CUST-456");

        // Assert
        assertThat(customerAlerts).hasSize(2); // alert1 and alert3
        assertThat(customerAlerts).extracting("customerId").containsOnly("CUST-456");
    }

    @Test
    @DisplayName("Should find alert by transfer reference")
    void should_FindAlert_When_TransferReferenceProvided() {
        // Act
        Optional<AmlAlert> found = amlAlertRepository.findByTransferReference("TRF-789");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getTransferReference()).isEqualTo("TRF-789");
    }

    @Test
    @DisplayName("Should return empty when transfer reference not found")
    void should_ReturnEmpty_When_TransferReferenceNotFound() {
        // Act
        Optional<AmlAlert> found = amlAlertRepository.findByTransferReference("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find pending review alerts")
    void should_FindPendingReview_When_OpenOrUnderReview() {
        // Act
        List<AmlAlert> pendingReview = amlAlertRepository.findPendingReview();

        // Assert
        assertThat(pendingReview).hasSize(2); // alert1 (OPEN) and alert2 (UNDER_REVIEW)
        assertThat(pendingReview).extracting("status")
                .containsOnly(AlertStatus.OPEN, AlertStatus.UNDER_REVIEW);
    }

    @Test
    @DisplayName("Should find high risk open alerts")
    void should_FindHighRiskOpenAlerts_When_HighOrCriticalRiskAndOpen() {
        // Act
        List<AmlAlert> highRiskOpen = amlAlertRepository.findHighRiskOpenAlerts();

        // Assert
        assertThat(highRiskOpen).hasSize(1); // Only alert1 (HIGH risk and OPEN status)
        assertThat(highRiskOpen.get(0).getRiskLevel()).isIn(RiskLevel.HIGH, RiskLevel.CRITICAL);
        assertThat(highRiskOpen.get(0).getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    @DisplayName("Should find alerts by date range")
    void should_FindAlerts_When_DateRangeProvided() {
        // Arrange
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(1);

        // Act
        List<AmlAlert> alerts = amlAlertRepository.findByDateRange(start, end);

        // Assert
        assertThat(alerts).hasSize(3); // All alerts within range
    }

    @Test
    @DisplayName("Should count alerts by status")
    void should_CountAlerts_When_StatusProvided() {
        // Act
        Long count = amlAlertRepository.countByStatus(AlertStatus.OPEN);

        // Assert
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Should count alerts by risk level")
    void should_CountAlerts_When_RiskLevelProvided() {
        // Act
        Long count = amlAlertRepository.countByRiskLevel(RiskLevel.HIGH);

        // Assert
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Should count alerts by account number")
    void should_CountAlerts_When_AccountNumberProvided() {
        // Act
        Long count = amlAlertRepository.countByAccountNumber("ACC-123");

        // Assert
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Should find recent alerts")
    void should_FindRecentAlerts_When_Since24Hours() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusDays(1);

        // Act
        List<AmlAlert> recentAlerts = amlAlertRepository.findRecentAlerts(since);

        // Assert
        assertThat(recentAlerts).hasSize(3); // All alerts are recent
    }

    @Test
    @DisplayName("Should update alert successfully")
    void should_UpdateAlert_When_StatusChanged() {
        // Arrange
        AmlAlert alert = amlAlertRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-123").get(0);
        alert.setStatus(AlertStatus.CLEARED);
        alert.setReviewedBy("reviewer@bank.com");
        alert.setReviewedAt(LocalDateTime.now());

        // Act
        amlAlertRepository.save(alert);
        AmlAlert updated = amlAlertRepository.findById(alert.getAlertId()).orElseThrow();

        // Assert
        assertThat(updated.getStatus()).isEqualTo(AlertStatus.CLEARED);
        assertThat(updated.getReviewedBy()).isEqualTo("reviewer@bank.com");
        assertThat(updated.getReviewedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should delete alert successfully")
    void should_DeleteAlert_When_Requested() {
        // Arrange
        AmlAlert alert = amlAlertRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-123").get(0);

        // Act
        amlAlertRepository.delete(alert);
        Optional<AmlAlert> found = amlAlertRepository.findById(alert.getAlertId());

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all alerts")
    void should_CountAllAlerts_When_Called() {
        // Act
        long count = amlAlertRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all alerts")
    void should_FindAllAlerts_When_Called() {
        // Act
        List<AmlAlert> all = amlAlertRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle multiple statuses")
    void should_HandleMultipleStatuses_When_Queried() {
        // Act
        Long openCount = amlAlertRepository.countByStatus(AlertStatus.OPEN);
        Long underReviewCount = amlAlertRepository.countByStatus(AlertStatus.UNDER_REVIEW);
        Long closedCount = amlAlertRepository.countByStatus(AlertStatus.CLOSED);

        // Assert
        assertThat(openCount).isEqualTo(1);
        assertThat(underReviewCount).isEqualTo(1);
        assertThat(closedCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Should handle multiple risk levels")
    void should_HandleMultipleRiskLevels_When_Queried() {
        // Act
        Long lowCount = amlAlertRepository.countByRiskLevel(RiskLevel.LOW);
        Long highCount = amlAlertRepository.countByRiskLevel(RiskLevel.HIGH);
        Long criticalCount = amlAlertRepository.countByRiskLevel(RiskLevel.CRITICAL);

        // Assert
        assertThat(lowCount).isEqualTo(1);
        assertThat(highCount).isEqualTo(1);
        assertThat(criticalCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Should handle alerts with null transfer reference")
    void should_HandleNullTransferReference_When_Saved() {
        // Arrange
        AmlAlert alertWithoutTransfer = AmlAlert.builder()
                .alertId("AML-NO-TRF")
                .alertType(AlertType.HIGH_RISK_CUSTOMER)
                .status(AlertStatus.OPEN)
                .accountNumber("ACC-999")
                .riskScore(50)
                .riskLevel(RiskLevel.MEDIUM)
                .build();

        // Act
        AmlAlert saved = amlAlertRepository.save(alertWithoutTransfer);
        AmlAlert found = amlAlertRepository.findById(saved.getAlertId()).orElseThrow();

        // Assert
        assertThat(found.getTransferReference()).isNull();
    }

    @Test
    @DisplayName("Should handle alerts with additional data")
    void should_HandleAdditionalData_When_Saved() {
        // Arrange
        AmlAlert alertWithData = AmlAlert.builder()
                .alertId("AML-DATA")
                .alertType(AlertType.UNUSUAL_PATTERN)
                .status(AlertStatus.OPEN)
                .accountNumber("ACC-888")
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .additionalData("{\"ip\":\"192.168.1.1\",\"device\":\"mobile\"}")
                .build();

        // Act
        AmlAlert saved = amlAlertRepository.save(alertWithData);
        AmlAlert found = amlAlertRepository.findById(saved.getAlertId()).orElseThrow();

        // Assert
        assertThat(found.getAdditionalData()).contains("ip");
        assertThat(found.getAdditionalData()).contains("192.168.1.1");
    }
}
