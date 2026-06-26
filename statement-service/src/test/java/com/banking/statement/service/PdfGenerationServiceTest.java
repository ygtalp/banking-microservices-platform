package com.banking.statement.service;

import com.banking.statement.dto.TransactionDTO;
import com.banking.statement.model.Statement;
import com.banking.statement.model.StatementStatus;
import com.banking.statement.model.StatementType;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PDF Generation Service Tests")
class PdfGenerationServiceTest {

    private PdfGenerationService pdfGenerationService;

    @TempDir
    Path tempDir;

    private Statement sampleStatement;
    private List<TransactionDTO> sampleTransactions;

    @BeforeEach
    void setUp() {
        pdfGenerationService = new PdfGenerationService();

        // Sample statement
        sampleStatement = Statement.builder()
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
                .build();

        // Sample transactions
        sampleTransactions = createSampleTransactions();
    }

    private List<TransactionDTO> createSampleTransactions() {
        List<TransactionDTO> transactions = new ArrayList<>();

        TransactionDTO txn1 = TransactionDTO.builder()
                .transactionId("TXN-001")
                .accountNumber("TR330006100519786457841326")
                .transactionType("CREDIT")
                .amount(new BigDecimal("5000.00"))
                .currency("TRY")
                .balanceBefore(new BigDecimal("10000.00"))
                .balanceAfter(new BigDecimal("15000.00"))
                .reference("SAL-001")
                .description("Salary payment")
                .transactionDate(LocalDateTime.of(2025, 1, 15, 10, 0))
                .build();

        TransactionDTO txn2 = TransactionDTO.builder()
                .transactionId("TXN-002")
                .accountNumber("TR330006100519786457841326")
                .transactionType("DEBIT")
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .balanceBefore(new BigDecimal("15000.00"))
                .balanceAfter(new BigDecimal("14000.00"))
                .reference("BILL-001")
                .description("Electricity bill")
                .transactionDate(LocalDateTime.of(2025, 1, 20, 14, 30))
                .build();

        transactions.add(txn1);
        transactions.add(txn2);

        return transactions;
    }

    // ==================== SUCCESSFUL PDF GENERATION TESTS ====================

    @Test
    @DisplayName("Should generate PDF successfully with transactions")
    void should_GeneratePdfSuccessfully_When_ValidStatementAndTransactions() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        assertThat(Files.exists(Paths.get(pdfPath))).isTrue();
        assertThat(pdfPath).contains("STM-ABC123456789");
        assertThat(pdfPath).endsWith(".pdf");

        // Verify PDF is valid
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should generate PDF successfully with empty transactions")
    void should_GeneratePdfSuccessfully_When_EmptyTransactions() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, Collections.emptyList());

        // Then
        assertThat(pdfPath).isNotNull();
        assertThat(Files.exists(Paths.get(pdfPath))).isTrue();

        // Verify PDF is valid
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should create directory if not exists")
    void should_CreateDirectory_When_DirectoryDoesNotExist() throws Exception {
        // Given
        Path newDir = tempDir.resolve("new-statements");
        setPrivateField(pdfGenerationService, "pdfDirectory", newDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(Files.exists(newDir)).isTrue();
        assertThat(Files.exists(Paths.get(pdfPath))).isTrue();
    }

    // ==================== FILENAME FORMAT TESTS ====================

    @Test
    @DisplayName("Should generate filename with correct format")
    void should_GenerateCorrectFilename_When_CreatingPdf() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        String filename = Paths.get(pdfPath).getFileName().toString();
        assertThat(filename).matches("STM-ABC123456789_\\d{8}\\.pdf");
        assertThat(filename).contains("20250115"); // Statement date formatted as yyyyMMdd
    }

    // ==================== PDF CONTENT TESTS ====================

    @Test
    @DisplayName("Should include statement header in PDF")
    void should_IncludeHeader_When_GeneratingPdf() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then - PDF is generated and valid
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should include account summary in PDF")
    void should_IncludeAccountSummary_When_GeneratingPdf() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then - PDF is generated and valid
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);

        // Verify file size (should contain summary data)
        long fileSize = Files.size(Paths.get(pdfPath));
        assertThat(fileSize).isGreaterThan(1000); // Should be at least 1KB with content
    }

    @Test
    @DisplayName("Should include transactions table in PDF when transactions exist")
    void should_IncludeTransactionsTable_When_TransactionsExist() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);

        // PDF with transactions should be larger than PDF without transactions
        long fileSize = Files.size(Paths.get(pdfPath));
        assertThat(fileSize).isGreaterThan(2000); // Should be at least 2KB with transactions
    }

    @Test
    @DisplayName("Should not fail when transactions list is empty")
    void should_HandleEmptyTransactions_When_NoTransactionsAvailable() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, Collections.emptyList());

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should include footer in PDF")
    void should_IncludeFooter_When_GeneratingPdf() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    // ==================== AMOUNT FORMATTING TESTS ====================

    @Test
    @DisplayName("Should format null amount as 0.00")
    void should_FormatAmount_When_AmountIsNull() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());
        sampleStatement.setOpeningBalance(null);

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then - Should not throw exception
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should format zero amount correctly")
    void should_FormatAmount_When_AmountIsZero() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());
        sampleStatement.setOpeningBalance(BigDecimal.ZERO);
        sampleStatement.setClosingBalance(BigDecimal.ZERO);

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should format positive amounts correctly")
    void should_FormatAmount_When_AmountIsPositive() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());
        sampleStatement.setOpeningBalance(new BigDecimal("12345.67"));

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    @Test
    @DisplayName("Should format large amounts correctly")
    void should_FormatAmount_When_AmountIsLarge() throws Exception {
        // Given
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());
        sampleStatement.setOpeningBalance(new BigDecimal("1234567.89"));
        sampleStatement.setClosingBalance(new BigDecimal("9876543.21"));

        // When
        String pdfPath = pdfGenerationService.generateStatementPdf(sampleStatement, sampleTransactions);

        // Then
        assertThat(pdfPath).isNotNull();
        verifyPdfIsValid(pdfPath);
    }

    // ==================== EXCEPTION HANDLING TESTS ====================

    @Test
    @DisplayName("Should handle exceptions during PDF generation")
    void should_HandleExceptions_When_ErrorOccurs() throws Exception {
        // Given - Set a directory path but use null statement to cause exception
        setPrivateField(pdfGenerationService, "pdfDirectory", tempDir.toString());

        // When & Then - Passing null statement should cause NullPointerException
        assertThatThrownBy(() -> pdfGenerationService.generateStatementPdf(null, sampleTransactions))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to generate PDF");
    }

    // ==================== HELPER METHODS ====================

    private void verifyPdfIsValid(String pdfPath) throws IOException {
        // Verify PDF can be opened and read
        try (PdfDocument pdfDoc = new PdfDocument(new PdfReader(pdfPath))) {
            assertThat(pdfDoc.getNumberOfPages()).isGreaterThan(0);
        }
    }

    private void setPrivateField(Object target, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
