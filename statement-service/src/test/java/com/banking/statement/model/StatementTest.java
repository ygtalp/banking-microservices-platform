package com.banking.statement.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Statement Entity Tests")
class StatementTest {

    private Statement statement;

    @BeforeEach
    void setUp() {
        statement = Statement.builder()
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
                .status(StatementStatus.GENERATING)
                .requestedBy("user123")
                .build();
    }

    // ==================== MARK AS GENERATED TESTS ====================

    @Test
    @DisplayName("Should mark statement as GENERATED with file path and size")
    void should_MarkAsGenerated_When_PdfGenerated() {
        // Given
        String filePath = "/tmp/statements/STM-ABC123456789.pdf";
        Long fileSize = 1024L;

        // When
        statement.markAsGenerated(filePath, fileSize);

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.GENERATED);
        assertThat(statement.getPdfFilePath()).isEqualTo(filePath);
        assertThat(statement.getPdfFileSize()).isEqualTo(fileSize);
        assertThat(statement.getGeneratedAt()).isNotNull();
        assertThat(statement.getGeneratedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should update generatedAt timestamp when marked as GENERATED")
    void should_UpdateGeneratedAtTimestamp_When_MarkAsGenerated() {
        // Given
        LocalDateTime before = LocalDateTime.now();

        // When
        statement.markAsGenerated("/tmp/test.pdf", 1024L);

        // Then
        assertThat(statement.getGeneratedAt()).isAfterOrEqualTo(before);
        assertThat(statement.getGeneratedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    // ==================== MARK AS SENT TESTS ====================

    @Test
    @DisplayName("Should mark statement as SENT")
    void should_MarkAsSent_When_StatementSent() {
        // When
        statement.markAsSent();

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.SENT);
        assertThat(statement.getSentAt()).isNotNull();
        assertThat(statement.getNotificationSent()).isTrue();
    }

    @Test
    @DisplayName("Should update sentAt timestamp when marked as SENT")
    void should_UpdateSentAtTimestamp_When_MarkAsSent() {
        // Given
        LocalDateTime before = LocalDateTime.now();

        // When
        statement.markAsSent();

        // Then
        assertThat(statement.getSentAt()).isAfterOrEqualTo(before);
        assertThat(statement.getSentAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should set notificationSent to true when marked as SENT")
    void should_SetNotificationSentTrue_When_MarkAsSent() {
        // Given
        assertThat(statement.getNotificationSent()).isFalse();

        // When
        statement.markAsSent();

        // Then
        assertThat(statement.getNotificationSent()).isTrue();
    }

    // ==================== MARK AS DOWNLOADED TESTS ====================

    @Test
    @DisplayName("Should mark statement as DOWNLOADED")
    void should_MarkAsDownloaded_When_StatementDownloaded() {
        // When
        statement.markAsDownloaded();

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.DOWNLOADED);
        assertThat(statement.getDownloadedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should update downloadedAt timestamp when marked as DOWNLOADED")
    void should_UpdateDownloadedAtTimestamp_When_MarkAsDownloaded() {
        // Given
        LocalDateTime before = LocalDateTime.now();

        // When
        statement.markAsDownloaded();

        // Then
        assertThat(statement.getDownloadedAt()).isAfterOrEqualTo(before);
        assertThat(statement.getDownloadedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    // ==================== MARK AS FAILED TESTS ====================

    @Test
    @DisplayName("Should mark statement as FAILED with error message")
    void should_MarkAsFailed_When_ErrorOccurs() {
        // Given
        String errorMessage = "PDF generation failed: IO error";

        // When
        statement.markAsFailed(errorMessage);

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.FAILED);
        assertThat(statement.getErrorMessage()).isEqualTo(errorMessage);
    }

    @Test
    @DisplayName("Should preserve error message when marked as FAILED")
    void should_PreserveErrorMessage_When_MarkAsFailed() {
        // Given
        String errorMessage = "Service unavailable";

        // When
        statement.markAsFailed(errorMessage);

        // Then
        assertThat(statement.getErrorMessage()).isNotNull();
        assertThat(statement.getErrorMessage()).contains("Service unavailable");
    }

    // ==================== IS GENERATED TESTS ====================

    @Test
    @DisplayName("Should return true when status is GENERATED")
    void should_ReturnTrue_When_StatusIsGenerated() {
        // Given
        statement.setStatus(StatementStatus.GENERATED);

        // When
        boolean isGenerated = statement.isGenerated();

        // Then
        assertThat(isGenerated).isTrue();
    }

    @Test
    @DisplayName("Should return true when status is SENT")
    void should_ReturnTrue_When_StatusIsSent() {
        // Given
        statement.setStatus(StatementStatus.SENT);

        // When
        boolean isGenerated = statement.isGenerated();

        // Then
        assertThat(isGenerated).isTrue();
    }

    @Test
    @DisplayName("Should return true when status is DOWNLOADED")
    void should_ReturnTrue_When_StatusIsDownloaded() {
        // Given
        statement.setStatus(StatementStatus.DOWNLOADED);

        // When
        boolean isGenerated = statement.isGenerated();

        // Then
        assertThat(isGenerated).isTrue();
    }

    @Test
    @DisplayName("Should return false when status is GENERATING")
    void should_ReturnFalse_When_StatusIsGenerating() {
        // Given
        statement.setStatus(StatementStatus.GENERATING);

        // When
        boolean isGenerated = statement.isGenerated();

        // Then
        assertThat(isGenerated).isFalse();
    }

    @Test
    @DisplayName("Should return false when status is FAILED")
    void should_ReturnFalse_When_StatusIsFailed() {
        // Given
        statement.setStatus(StatementStatus.FAILED);

        // When
        boolean isGenerated = statement.isGenerated();

        // Then
        assertThat(isGenerated).isFalse();
    }

    // ==================== IS AVAILABLE FOR DOWNLOAD TESTS ====================

    @Test
    @DisplayName("Should return true when PDF file path exists")
    void should_ReturnTrue_When_PdfFilePathExists() {
        // Given
        statement.setPdfFilePath("/tmp/statements/test.pdf");

        // When
        boolean isAvailable = statement.isAvailableForDownload();

        // Then
        assertThat(isAvailable).isTrue();
    }

    @Test
    @DisplayName("Should return false when PDF file path is null")
    void should_ReturnFalse_When_PdfFilePathIsNull() {
        // Given
        statement.setPdfFilePath(null);

        // When
        boolean isAvailable = statement.isAvailableForDownload();

        // Then
        assertThat(isAvailable).isFalse();
    }

    @Test
    @DisplayName("Should return false when PDF file path is empty")
    void should_ReturnFalse_When_PdfFilePathIsEmpty() {
        // Given
        statement.setPdfFilePath("");

        // When
        boolean isAvailable = statement.isAvailableForDownload();

        // Then
        assertThat(isAvailable).isFalse();
    }

    // ==================== BUILDER PATTERN TESTS ====================

    @Test
    @DisplayName("Should build statement with all fields")
    void should_BuildStatement_When_AllFieldsProvided() {
        // When
        Statement built = Statement.builder()
                .statementId("STM-TEST123456")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-TEST123")
                .statementType(StatementType.ANNUAL)
                .statementDate(LocalDate.of(2025, 12, 31))
                .periodStart(LocalDate.of(2025, 1, 1))
                .periodEnd(LocalDate.of(2025, 12, 31))
                .openingBalance(new BigDecimal("5000.00"))
                .closingBalance(new BigDecimal("10000.00"))
                .totalCredits(new BigDecimal("7000.00"))
                .totalDebits(new BigDecimal("2000.00"))
                .transactionCount(50)
                .status(StatementStatus.GENERATED)
                .pdfFilePath("/tmp/test.pdf")
                .pdfFileSize(2048L)
                .requestedBy("testuser")
                .notificationSent(true)
                .build();

        // Then
        assertThat(built.getStatementId()).isEqualTo("STM-TEST123456");
        assertThat(built.getAccountNumber()).isEqualTo("TR330006100519786457841326");
        assertThat(built.getCustomerId()).isEqualTo("CUS-TEST123");
        assertThat(built.getStatementType()).isEqualTo(StatementType.ANNUAL);
        assertThat(built.getOpeningBalance()).isEqualByComparingTo(new BigDecimal("5000.00"));
        assertThat(built.getClosingBalance()).isEqualByComparingTo(new BigDecimal("10000.00"));
        assertThat(built.getTotalCredits()).isEqualByComparingTo(new BigDecimal("7000.00"));
        assertThat(built.getTotalDebits()).isEqualByComparingTo(new BigDecimal("2000.00"));
        assertThat(built.getTransactionCount()).isEqualTo(50);
        assertThat(built.getStatus()).isEqualTo(StatementStatus.GENERATED);
        assertThat(built.getPdfFilePath()).isEqualTo("/tmp/test.pdf");
        assertThat(built.getPdfFileSize()).isEqualTo(2048L);
        assertThat(built.getNotificationSent()).isTrue();
    }

    // ==================== DEFAULT VALUES TESTS ====================

    @Test
    @DisplayName("Should have default status GENERATING")
    void should_HaveDefaultStatus_When_NotSpecified() {
        // When
        Statement newStatement = Statement.builder()
                .statementId("STM-NEW")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.MONTHLY)
                .statementDate(LocalDate.now())
                .periodStart(LocalDate.now())
                .periodEnd(LocalDate.now())
                .build();

        // Then
        assertThat(newStatement.getStatus()).isEqualTo(StatementStatus.GENERATING);
    }

    @Test
    @DisplayName("Should have default notificationSent false")
    void should_HaveDefaultNotificationSentFalse_When_NotSpecified() {
        // When
        Statement newStatement = Statement.builder()
                .statementId("STM-NEW")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.MONTHLY)
                .statementDate(LocalDate.now())
                .periodStart(LocalDate.now())
                .periodEnd(LocalDate.now())
                .build();

        // Then
        assertThat(newStatement.getNotificationSent()).isFalse();
    }

    // ==================== STATE TRANSITION TESTS ====================

    @Test
    @DisplayName("Should transition from GENERATING to GENERATED")
    void should_TransitionFromGeneratingToGenerated_When_MarkAsGenerated() {
        // Given
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.GENERATING);

        // When
        statement.markAsGenerated("/tmp/test.pdf", 1024L);

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.GENERATED);
    }

    @Test
    @DisplayName("Should transition from GENERATED to SENT")
    void should_TransitionFromGeneratedToSent_When_MarkAsSent() {
        // Given
        statement.markAsGenerated("/tmp/test.pdf", 1024L);
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.GENERATED);

        // When
        statement.markAsSent();

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.SENT);
    }

    @Test
    @DisplayName("Should transition from SENT to DOWNLOADED")
    void should_TransitionFromSentToDownloaded_When_MarkAsDownloaded() {
        // Given
        statement.markAsGenerated("/tmp/test.pdf", 1024L);
        statement.markAsSent();
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.SENT);

        // When
        statement.markAsDownloaded();

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.DOWNLOADED);
    }

    @Test
    @DisplayName("Should transition from GENERATING to FAILED on error")
    void should_TransitionFromGeneratingToFailed_When_MarkAsFailed() {
        // Given
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.GENERATING);

        // When
        statement.markAsFailed("Error occurred");

        // Then
        assertThat(statement.getStatus()).isEqualTo(StatementStatus.FAILED);
    }
}
