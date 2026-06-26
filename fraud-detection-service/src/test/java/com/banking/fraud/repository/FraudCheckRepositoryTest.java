package com.banking.fraud.repository;

import com.banking.fraud.model.FraudCheck;
import com.banking.fraud.model.FraudCheckStatus;
import com.banking.fraud.model.RiskLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("FraudCheckRepository Database Tests")
class FraudCheckRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("fraud_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private FraudCheckRepository fraudCheckRepository;

    private FraudCheck fraudCheck1;
    private FraudCheck fraudCheck2;
    private FraudCheck fraudCheck3;

    @BeforeEach
    void setUp() {
        fraudCheckRepository.deleteAll();

        fraudCheck1 = FraudCheck.builder()
                .checkId("FRD-001")
                .transferReference("TRF-123")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("25000.00"))
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .reasons(new ArrayList<>())
                .checkedAt(LocalDateTime.now().minusHours(2))
                .build();

        fraudCheck2 = FraudCheck.builder()
                .checkId("FRD-002")
                .transferReference("TRF-456")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("55000.00"))
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .status(FraudCheckStatus.FLAGGED)
                .reasons(new ArrayList<>(Arrays.asList("High amount")))
                .checkedAt(LocalDateTime.now().minusMinutes(15))
                .build();

        fraudCheck3 = FraudCheck.builder()
                .checkId("FRD-003")
                .transferReference("TRF-789")
                .accountNumber("ACC-789")
                .amount(new BigDecimal("100000.00"))
                .riskScore(85)
                .riskLevel(RiskLevel.CRITICAL)
                .status(FraudCheckStatus.BLOCKED)
                .reasons(new ArrayList<>(Arrays.asList("High amount", "Velocity check")))
                .checkedAt(LocalDateTime.now())
                .build();

        fraudCheckRepository.saveAll(Arrays.asList(fraudCheck1, fraudCheck2, fraudCheck3));
    }

    @Test
    @DisplayName("Should save fraud check successfully")
    void should_SaveFraudCheck_When_ValidEntity() {
        // Arrange
        FraudCheck newCheck = FraudCheck.builder()
                .checkId("FRD-NEW")
                .transferReference("TRF-NEW")
                .accountNumber("ACC-NEW")
                .amount(new BigDecimal("10000.00"))
                .riskScore(10)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .checkedAt(LocalDateTime.now())
                .build();

        // Act
        FraudCheck saved = fraudCheckRepository.save(newCheck);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCheckId()).isEqualTo("FRD-NEW");
    }

    @Test
    @DisplayName("Should find fraud check by checkId")
    void should_FindFraudCheck_When_CheckIdProvided() {
        // Act
        Optional<FraudCheck> found = fraudCheckRepository.findByCheckId("FRD-001");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getTransferReference()).isEqualTo("TRF-123");
    }

    @Test
    @DisplayName("Should return empty when checkId not found")
    void should_ReturnEmpty_When_CheckIdNotFound() {
        // Act
        Optional<FraudCheck> found = fraudCheckRepository.findByCheckId("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find fraud checks by transfer reference")
    void should_FindFraudChecks_When_TransferReferenceProvided() {
        // Act
        List<FraudCheck> checks = fraudCheckRepository.findByTransferReference("TRF-123");

        // Assert
        assertThat(checks).hasSize(1);
        assertThat(checks.get(0).getCheckId()).isEqualTo("FRD-001");
    }

    @Test
    @DisplayName("Should find fraud checks by account number ordered by checkedAt desc")
    void should_FindFraudChecks_When_AccountNumberProvided() {
        // Act
        List<FraudCheck> checks = fraudCheckRepository.findByAccountNumberOrderByCheckedAtDesc("ACC-456");

        // Assert
        assertThat(checks).hasSize(2);
        assertThat(checks.get(0).getCheckId()).isEqualTo("FRD-002"); // Most recent first
        assertThat(checks.get(1).getCheckId()).isEqualTo("FRD-001");
    }

    @Test
    @DisplayName("Should find fraud checks by status")
    void should_FindFraudChecks_When_StatusProvided() {
        // Act
        List<FraudCheck> flagged = fraudCheckRepository.findByStatus(FraudCheckStatus.FLAGGED);

        // Assert
        assertThat(flagged).hasSize(1);
        assertThat(flagged.get(0).getCheckId()).isEqualTo("FRD-002");
    }

    @Test
    @DisplayName("Should find fraud checks by risk level")
    void should_FindFraudChecks_When_RiskLevelProvided() {
        // Act
        List<FraudCheck> critical = fraudCheckRepository.findByRiskLevel(RiskLevel.CRITICAL);

        // Assert
        assertThat(critical).hasSize(1);
        assertThat(critical.get(0).getCheckId()).isEqualTo("FRD-003");
    }

    @Test
    @DisplayName("Should find fraud checks by multiple statuses")
    void should_FindFraudChecks_When_MultipleStatusesProvided() {
        // Arrange
        List<FraudCheckStatus> statuses = Arrays.asList(FraudCheckStatus.FLAGGED, FraudCheckStatus.BLOCKED);

        // Act
        List<FraudCheck> checks = fraudCheckRepository.findByStatusIn(statuses);

        // Assert
        assertThat(checks).hasSize(2);
        assertThat(checks).extracting("status")
                .containsExactlyInAnyOrder(FraudCheckStatus.FLAGGED, FraudCheckStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should find recent checks by account since timestamp")
    void should_FindRecentChecks_When_SinceTimestampProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        List<FraudCheck> recentChecks = fraudCheckRepository.findRecentChecksByAccount("ACC-456", since);

        // Assert
        assertThat(recentChecks).hasSize(2);
        assertThat(recentChecks).extracting("checkId")
                .containsExactlyInAnyOrder("FRD-001", "FRD-002");
    }

    @Test
    @DisplayName("Should count recent checks by account since timestamp")
    void should_CountRecentChecks_When_SinceTimestampProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        Long count = fraudCheckRepository.countRecentChecksByAccount("ACC-456", since);

        // Assert
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should count by account and status since timestamp")
    void should_CountByAccountAndStatus_When_SinceTimestampProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(3);

        // Act
        Long count = fraudCheckRepository.countByAccountAndStatusSince("ACC-456", FraudCheckStatus.FLAGGED, since);

        // Assert
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should check if fraud check exists by checkId")
    void should_ReturnTrue_When_CheckIdExists() {
        // Act
        boolean exists = fraudCheckRepository.existsByCheckId("FRD-001");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when checkId does not exist")
    void should_ReturnFalse_When_CheckIdNotExists() {
        // Act
        boolean exists = fraudCheckRepository.existsByCheckId("INVALID");

        // Assert
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should handle empty results for non-existent account")
    void should_ReturnEmptyList_When_AccountNotFound() {
        // Act
        List<FraudCheck> checks = fraudCheckRepository.findByAccountNumberOrderByCheckedAtDesc("ACC-INVALID");

        // Assert
        assertThat(checks).isEmpty();
    }

    @Test
    @DisplayName("Should save fraud check with reasons list")
    void should_SaveReasonsCorrectly_When_MultipleReasons() {
        // Arrange
        FraudCheck check = FraudCheck.builder()
                .checkId("FRD-REASONS")
                .transferReference("TRF-REASONS")
                .accountNumber("ACC-REASONS")
                .amount(new BigDecimal("50000.00"))
                .riskScore(60)
                .riskLevel(RiskLevel.HIGH)
                .status(FraudCheckStatus.FLAGGED)
                .reasons(Arrays.asList("Velocity check", "High amount", "Daily limit"))
                .checkedAt(LocalDateTime.now())
                .build();

        // Act
        FraudCheck saved = fraudCheckRepository.save(check);
        FraudCheck found = fraudCheckRepository.findByCheckId("FRD-REASONS").orElseThrow();

        // Assert
        assertThat(found.getReasons()).hasSize(3);
        assertThat(found.getReasons()).containsExactlyInAnyOrder("Velocity check", "High amount", "Daily limit");
    }

    @Test
    @DisplayName("Should update fraud check status")
    void should_UpdateStatus_When_ReviewPerformed() {
        // Arrange
        FraudCheck check = fraudCheckRepository.findByCheckId("FRD-002").orElseThrow();
        check.setStatus(FraudCheckStatus.CLEARED);
        check.setReviewedBy("reviewer123");
        check.setReviewedAt(LocalDateTime.now());
        check.setReviewNotes("Legitimate transaction");

        // Act
        fraudCheckRepository.save(check);
        FraudCheck updated = fraudCheckRepository.findByCheckId("FRD-002").orElseThrow();

        // Assert
        assertThat(updated.getStatus()).isEqualTo(FraudCheckStatus.CLEARED);
        assertThat(updated.getReviewedBy()).isEqualTo("reviewer123");
        assertThat(updated.getReviewedAt()).isNotNull();
        assertThat(updated.getReviewNotes()).isEqualTo("Legitimate transaction");
    }

    @Test
    @DisplayName("Should handle BigDecimal precision for amount")
    void should_PreserveBigDecimalPrecision_When_Saved() {
        // Arrange
        FraudCheck check = FraudCheck.builder()
                .checkId("FRD-PREC")
                .transferReference("TRF-PREC")
                .accountNumber("ACC-PREC")
                .amount(new BigDecimal("12345.67"))
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .checkedAt(LocalDateTime.now())
                .build();

        // Act
        fraudCheckRepository.save(check);
        FraudCheck found = fraudCheckRepository.findByCheckId("FRD-PREC").orElseThrow();

        // Assert
        assertThat(found.getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
        assertThat(found.getAmount().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should delete fraud check")
    void should_DeleteFraudCheck_When_Requested() {
        // Arrange
        FraudCheck check = fraudCheckRepository.findByCheckId("FRD-001").orElseThrow();

        // Act
        fraudCheckRepository.delete(check);
        Optional<FraudCheck> found = fraudCheckRepository.findByCheckId("FRD-001");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all fraud checks")
    void should_CountAllFraudChecks_When_Called() {
        // Act
        long count = fraudCheckRepository.count();

        // Assert
        assertThat(count).isEqualTo(3L);
    }

    @Test
    @DisplayName("Should find all fraud checks")
    void should_FindAllFraudChecks_When_Called() {
        // Act
        List<FraudCheck> all = fraudCheckRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle null metadata")
    void should_HandleNullMetadata_When_NotProvided() {
        // Arrange
        FraudCheck check = FraudCheck.builder()
                .checkId("FRD-NULL")
                .transferReference("TRF-NULL")
                .accountNumber("ACC-NULL")
                .amount(BigDecimal.TEN)
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .checkedAt(LocalDateTime.now())
                .metadata(null)
                .build();

        // Act
        fraudCheckRepository.save(check);
        FraudCheck found = fraudCheckRepository.findByCheckId("FRD-NULL").orElseThrow();

        // Assert
        assertThat(found.getMetadata()).isNull();
    }

    @Test
    @DisplayName("Should order results by checkedAt descending")
    void should_OrderByCheckedAtDesc_When_FindingByAccount() {
        // Arrange - fraudCheck2 is more recent than fraudCheck1

        // Act
        List<FraudCheck> checks = fraudCheckRepository.findByAccountNumberOrderByCheckedAtDesc("ACC-456");

        // Assert
        assertThat(checks).hasSize(2);
        assertThat(checks.get(0).getCheckedAt()).isAfter(checks.get(1).getCheckedAt());
    }

    @Test
    @DisplayName("Should filter checks within time window")
    void should_FilterByTimeWindow_When_CountingRecent() {
        // Arrange
        LocalDateTime since30Min = LocalDateTime.now().minusMinutes(30);

        // Act
        Long count = fraudCheckRepository.countRecentChecksByAccount("ACC-456", since30Min);

        // Assert - Only fraudCheck2 is within 30 minutes
        assertThat(count).isEqualTo(1L);
    }
}
