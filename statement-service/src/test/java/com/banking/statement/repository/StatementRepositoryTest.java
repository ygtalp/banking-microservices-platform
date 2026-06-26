package com.banking.statement.repository;

import com.banking.statement.model.Statement;
import com.banking.statement.model.StatementStatus;
import com.banking.statement.model.StatementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Statement Repository Tests")
class StatementRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("statement_test_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired
    private StatementRepository statementRepository;

    private Statement sampleStatement1;
    private Statement sampleStatement2;

    @BeforeEach
    void setUp() {
        statementRepository.deleteAll();

        sampleStatement1 = Statement.builder()
                .statementId("STM-ABC123456789")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.MONTHLY)
                .statementDate(LocalDate.of(2025, 1, 15))
                .periodStart(LocalDate.of(2025, 1, 1))
                .periodEnd(LocalDate.of(2025, 1, 31))
                .openingBalance(new BigDecimal("10000.00"))
                .closingBalance(new BigDecimal("15000.00"))
                .totalCredits(new BigDecimal("8000.00"))
                .totalDebits(new BigDecimal("3000.00"))
                .transactionCount(10)
                .status(StatementStatus.GENERATED)
                .requestedBy("user123")
                .createdAt(LocalDateTime.now())
                .build();

        sampleStatement2 = Statement.builder()
                .statementId("STM-XYZ987654321")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.QUARTERLY)
                .statementDate(LocalDate.of(2025, 2, 15))
                .periodStart(LocalDate.of(2025, 1, 1))
                .periodEnd(LocalDate.of(2025, 3, 31))
                .openingBalance(new BigDecimal("15000.00"))
                .closingBalance(new BigDecimal("20000.00"))
                .totalCredits(new BigDecimal("10000.00"))
                .totalDebits(new BigDecimal("5000.00"))
                .transactionCount(20)
                .status(StatementStatus.GENERATED)
                .requestedBy("user123")
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==================== FIND BY STATEMENT ID TESTS ====================

    @Test
    @DisplayName("Should find statement by statementId")
    void should_FindStatement_When_StatementIdExists() {
        // Given
        statementRepository.save(sampleStatement1);

        // When
        Optional<Statement> found = statementRepository.findByStatementId("STM-ABC123456789");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getStatementId()).isEqualTo("STM-ABC123456789");
        assertThat(found.get().getAccountNumber()).isEqualTo("TR330006100519786457841326");
    }

    @Test
    @DisplayName("Should return empty when statementId not found")
    void should_ReturnEmpty_When_StatementIdNotFound() {
        // When
        Optional<Statement> found = statementRepository.findByStatementId("STM-NOTFOUND");

        // Then
        assertThat(found).isEmpty();
    }

    // ==================== FIND BY ACCOUNT NUMBER TESTS ====================

    @Test
    @DisplayName("Should find statements by account number ordered by date DESC")
    void should_FindStatementsByAccountNumber_When_StatementsExist() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByAccountNumberOrderByStatementDateDesc(
                "TR330006100519786457841326");

        // Then
        assertThat(statements).hasSize(2);
        assertThat(statements.get(0).getStatementDate()).isAfter(statements.get(1).getStatementDate());
        assertThat(statements.get(0).getStatementId()).isEqualTo("STM-XYZ987654321"); // Most recent first
    }

    @Test
    @DisplayName("Should return empty list when no statements for account")
    void should_ReturnEmptyList_When_NoStatementsForAccount() {
        // When
        List<Statement> statements = statementRepository.findByAccountNumberOrderByStatementDateDesc(
                "TR990000000000000000000000");

        // Then
        assertThat(statements).isEmpty();
    }

    // ==================== FIND BY CUSTOMER ID TESTS ====================

    @Test
    @DisplayName("Should find statements by customer ID ordered by date DESC")
    void should_FindStatementsByCustomerId_When_StatementsExist() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByCustomerIdOrderByStatementDateDesc("CUS-USER123");

        // Then
        assertThat(statements).hasSize(2);
        assertThat(statements.get(0).getStatementDate()).isAfter(statements.get(1).getStatementDate());
    }

    @Test
    @DisplayName("Should return empty list when no statements for customer")
    void should_ReturnEmptyList_When_NoStatementsForCustomer() {
        // When
        List<Statement> statements = statementRepository.findByCustomerIdOrderByStatementDateDesc("CUS-NOTFOUND");

        // Then
        assertThat(statements).isEmpty();
    }

    // ==================== FIND BY STATUS TESTS ====================

    @Test
    @DisplayName("Should find statements by status GENERATING")
    void should_FindStatementsByStatus_When_StatusIsGenerating() {
        // Given
        sampleStatement1.setStatus(StatementStatus.GENERATING);
        statementRepository.save(sampleStatement1);

        // When
        List<Statement> statements = statementRepository.findByStatus(StatementStatus.GENERATING);

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatus()).isEqualTo(StatementStatus.GENERATING);
    }

    @Test
    @DisplayName("Should find statements by status GENERATED")
    void should_FindStatementsByStatus_When_StatusIsGenerated() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByStatus(StatementStatus.GENERATED);

        // Then
        assertThat(statements).hasSize(2);
        statements.forEach(stmt -> assertThat(stmt.getStatus()).isEqualTo(StatementStatus.GENERATED));
    }

    @Test
    @DisplayName("Should find statements by status SENT")
    void should_FindStatementsByStatus_When_StatusIsSent() {
        // Given
        sampleStatement1.markAsSent();
        statementRepository.save(sampleStatement1);

        // When
        List<Statement> statements = statementRepository.findByStatus(StatementStatus.SENT);

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatus()).isEqualTo(StatementStatus.SENT);
    }

    @Test
    @DisplayName("Should find statements by status DOWNLOADED")
    void should_FindStatementsByStatus_When_StatusIsDownloaded() {
        // Given
        sampleStatement1.markAsDownloaded();
        statementRepository.save(sampleStatement1);

        // When
        List<Statement> statements = statementRepository.findByStatus(StatementStatus.DOWNLOADED);

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatus()).isEqualTo(StatementStatus.DOWNLOADED);
    }

    @Test
    @DisplayName("Should find statements by status FAILED")
    void should_FindStatementsByStatus_When_StatusIsFailed() {
        // Given
        sampleStatement1.markAsFailed("PDF generation failed");
        statementRepository.save(sampleStatement1);

        // When
        List<Statement> statements = statementRepository.findByStatus(StatementStatus.FAILED);

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatus()).isEqualTo(StatementStatus.FAILED);
    }

    // ==================== FIND BY ACCOUNT AND DATE RANGE TESTS ====================

    @Test
    @DisplayName("Should find statements by account and date range")
    void should_FindStatementsByAccountAndDateRange_When_InRange() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByAccountAndDateRange(
                "TR330006100519786457841326",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31)
        );

        // Then
        assertThat(statements).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty when no statements in date range")
    void should_ReturnEmpty_When_NoStatementsInDateRange() {
        // Given
        statementRepository.save(sampleStatement1);

        // When
        List<Statement> statements = statementRepository.findByAccountAndDateRange(
                "TR330006100519786457841326",
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 12, 31)
        );

        // Then
        assertThat(statements).isEmpty();
    }

    // ==================== FIND BY ACCOUNT AND TYPE TESTS ====================

    @Test
    @DisplayName("Should find statements by account and type MONTHLY")
    void should_FindStatementsByAccountAndType_When_TypeIsMonthly() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByAccountAndType(
                "TR330006100519786457841326",
                StatementType.MONTHLY
        );

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatementType()).isEqualTo(StatementType.MONTHLY);
    }

    @Test
    @DisplayName("Should find statements by account and type QUARTERLY")
    void should_FindStatementsByAccountAndType_When_TypeIsQuarterly() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        List<Statement> statements = statementRepository.findByAccountAndType(
                "TR330006100519786457841326",
                StatementType.QUARTERLY
        );

        // Then
        assertThat(statements).hasSize(1);
        assertThat(statements.get(0).getStatementType()).isEqualTo(StatementType.QUARTERLY);
    }

    // ==================== COUNT TESTS ====================

    @Test
    @DisplayName("Should count statements by account number")
    void should_CountStatementsByAccountNumber_When_StatementsExist() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        Long count = statementRepository.countByAccountNumber("TR330006100519786457841326");

        // Then
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should return zero when no statements for account")
    void should_ReturnZero_When_NoStatementsForAccount() {
        // When
        Long count = statementRepository.countByAccountNumber("TR990000000000000000000000");

        // Then
        assertThat(count).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should count statements by customer ID")
    void should_CountStatementsByCustomerId_When_StatementsExist() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        Long count = statementRepository.countByCustomerId("CUS-USER123");

        // Then
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should count statements by account and status")
    void should_CountStatementsByAccountAndStatus_When_StatementsExist() {
        // Given
        statementRepository.save(sampleStatement1);
        statementRepository.save(sampleStatement2);

        // When
        Long count = statementRepository.countByAccountAndStatus(
                "TR330006100519786457841326",
                StatementStatus.GENERATED
        );

        // Then
        assertThat(count).isEqualTo(2L);
    }

    // ==================== SAVE AND UPDATE TESTS ====================

    @Test
    @DisplayName("Should save statement successfully")
    void should_SaveStatement_When_ValidStatement() {
        // When
        Statement saved = statementRepository.save(sampleStatement1);

        // Then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatementId()).isEqualTo("STM-ABC123456789");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should update statement successfully")
    void should_UpdateStatement_When_StatementExists() {
        // Given
        Statement saved = statementRepository.save(sampleStatement1);

        // When
        saved.markAsDownloaded();
        Statement updated = statementRepository.save(saved);

        // Then
        assertThat(updated.getStatus()).isEqualTo(StatementStatus.DOWNLOADED);
        assertThat(updated.getDownloadedAt()).isNotNull();
    }

    // ==================== BIGDECIMAL PRECISION TESTS ====================

    @Test
    @DisplayName("Should preserve BigDecimal precision for opening balance")
    void should_PreserveBigDecimalPrecision_When_SavingOpeningBalance() {
        // Given
        sampleStatement1.setOpeningBalance(new BigDecimal("12345.67"));

        // When
        Statement saved = statementRepository.save(sampleStatement1);
        Statement found = statementRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertThat(found.getOpeningBalance()).isEqualByComparingTo(new BigDecimal("12345.67"));
    }

    @Test
    @DisplayName("Should preserve BigDecimal precision for closing balance")
    void should_PreserveBigDecimalPrecision_When_SavingClosingBalance() {
        // Given
        sampleStatement1.setClosingBalance(new BigDecimal("98765.43"));

        // When
        Statement saved = statementRepository.save(sampleStatement1);
        Statement found = statementRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertThat(found.getClosingBalance()).isEqualByComparingTo(new BigDecimal("98765.43"));
    }

    @Test
    @DisplayName("Should preserve BigDecimal precision for total credits")
    void should_PreserveBigDecimalPrecision_When_SavingTotalCredits() {
        // Given
        sampleStatement1.setTotalCredits(new BigDecimal("55555.55"));

        // When
        Statement saved = statementRepository.save(sampleStatement1);
        Statement found = statementRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertThat(found.getTotalCredits()).isEqualByComparingTo(new BigDecimal("55555.55"));
    }

    @Test
    @DisplayName("Should preserve BigDecimal precision for total debits")
    void should_PreserveBigDecimalPrecision_When_SavingTotalDebits() {
        // Given
        sampleStatement1.setTotalDebits(new BigDecimal("33333.33"));

        // When
        Statement saved = statementRepository.save(sampleStatement1);
        Statement found = statementRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertThat(found.getTotalDebits()).isEqualByComparingTo(new BigDecimal("33333.33"));
    }
}
