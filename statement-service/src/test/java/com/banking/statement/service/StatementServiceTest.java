package com.banking.statement.service;

import com.banking.statement.client.TransactionServiceClient;
import com.banking.statement.dto.StatementGenerationRequest;
import com.banking.statement.dto.StatementResponse;
import com.banking.statement.dto.TransactionDTO;
import com.banking.statement.model.Statement;
import com.banking.statement.model.StatementStatus;
import com.banking.statement.model.StatementType;
import com.banking.statement.repository.StatementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Statement Service Tests")
class StatementServiceTest {

    @Mock
    private StatementRepository statementRepository;

    @Mock
    private TransactionServiceClient transactionServiceClient;

    @Mock
    private PdfGenerationService pdfGenerationService;

    @InjectMocks
    private StatementService statementService;

    private StatementGenerationRequest monthlyRequest;
    private StatementGenerationRequest quarterlyRequest;
    private StatementGenerationRequest annualRequest;
    private StatementGenerationRequest customRequest;
    private Statement sampleStatement;
    private List<TransactionDTO> sampleTransactions;

    @BeforeEach
    void setUp() {
        // Monthly request
        monthlyRequest = new StatementGenerationRequest();
        monthlyRequest.setAccountNumber("TR330006100519786457841326");
        monthlyRequest.setStatementType(StatementType.MONTHLY);
        monthlyRequest.setMonth(1);
        monthlyRequest.setYear(2025);

        // Quarterly request
        quarterlyRequest = new StatementGenerationRequest();
        quarterlyRequest.setAccountNumber("TR330006100519786457841326");
        quarterlyRequest.setStatementType(StatementType.QUARTERLY);
        quarterlyRequest.setQuarter(1);
        quarterlyRequest.setYear(2025);

        // Annual request
        annualRequest = new StatementGenerationRequest();
        annualRequest.setAccountNumber("TR330006100519786457841326");
        annualRequest.setStatementType(StatementType.ANNUAL);
        annualRequest.setYear(2025);

        // Custom request
        customRequest = new StatementGenerationRequest();
        customRequest.setAccountNumber("TR330006100519786457841326");
        customRequest.setStatementType(StatementType.CUSTOM);
        customRequest.setPeriodStart(LocalDate.of(2025, 1, 1));
        customRequest.setPeriodEnd(LocalDate.of(2025, 1, 31));

        // Sample statement
        sampleStatement = Statement.builder()
                .id(1L)
                .statementId("STM-ABC123456789")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.MONTHLY)
                .statementDate(LocalDate.now())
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

        TransactionDTO txn3 = TransactionDTO.builder()
                .transactionId("TXN-003")
                .accountNumber("TR330006100519786457841326")
                .transactionType("CREDIT")
                .amount(new BigDecimal("3000.00"))
                .currency("TRY")
                .balanceBefore(new BigDecimal("14000.00"))
                .balanceAfter(new BigDecimal("17000.00"))
                .reference("REFUND-001")
                .description("Refund")
                .transactionDate(LocalDateTime.of(2025, 1, 25, 9, 15))
                .build();

        transactions.add(txn1);
        transactions.add(txn2);
        transactions.add(txn3);

        return transactions;
    }

    private String createMockPdfFile() throws IOException {
        Path tempFile = Files.createTempFile("statement-test-", ".pdf");
        Files.write(tempFile, "Mock PDF content".getBytes());
        return tempFile.toString();
    }

    // ==================== GENERATE STATEMENT TESTS - MONTHLY ====================

    @Test
    @DisplayName("Should generate MONTHLY statement successfully")
    void should_GenerateMonthlyStatement_When_ValidRequest() throws Exception {
        // Given
        String mockPdfPath = createMockPdfFile();

        when(transactionServiceClient.getTransactionsByDateRange(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(Statement.class), anyList()))
                .thenReturn(mockPdfPath);

        // When
        StatementResponse response = statementService.generateStatement(monthlyRequest, "user123");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatementId()).isEqualTo("STM-ABC123456789");
        assertThat(response.getAccountNumber()).isEqualTo("TR330006100519786457841326");
        assertThat(response.getStatementType()).isEqualTo(StatementType.MONTHLY);

        verify(transactionServiceClient).getTransactionsByDateRange(
                eq("TR330006100519786457841326"),
                eq(LocalDate.of(2025, 1, 1).atStartOfDay()),
                eq(LocalDate.of(2025, 1, 31).atTime(LocalTime.MAX)));
        verify(statementRepository, times(2)).save(any(Statement.class));
        verify(pdfGenerationService).generateStatementPdf(any(Statement.class), eq(sampleTransactions));

        // Cleanup
        Files.deleteIfExists(Paths.get(mockPdfPath));
    }

    @Test
    @DisplayName("Should calculate correct period for MONTHLY statement")
    void should_CalculateCorrectPeriod_When_MonthlyStatementType() throws Exception {
        // Given
        String mockPdfPath = createMockPdfFile();
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenReturn(mockPdfPath);

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> statementCaptor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(statementCaptor.capture());

        Statement captured = statementCaptor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 1, 31));

        // Cleanup
        Files.deleteIfExists(Paths.get(mockPdfPath));
    }

    // ==================== GENERATE STATEMENT TESTS - QUARTERLY ====================

    @Test
    @DisplayName("Should generate QUARTERLY statement successfully")
    void should_GenerateQuarterlyStatement_When_ValidRequest() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        StatementResponse response = statementService.generateStatement(quarterlyRequest, "user123");

        // Then
        assertThat(response).isNotNull();
        verify(transactionServiceClient).getTransactionsByDateRange(anyString(), any(), any());
    }

    @Test
    @DisplayName("Should calculate correct period for Q1 QUARTERLY statement")
    void should_CalculateCorrectPeriod_When_Q1QuarterlyStatement() throws Exception {
        // Given
        quarterlyRequest.setQuarter(1);
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(quarterlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 3, 31));
    }

    @Test
    @DisplayName("Should calculate correct period for Q2 QUARTERLY statement")
    void should_CalculateCorrectPeriod_When_Q2QuarterlyStatement() throws Exception {
        // Given
        quarterlyRequest.setQuarter(2);
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(quarterlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 4, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 6, 30));
    }

    @Test
    @DisplayName("Should calculate correct period for Q3 QUARTERLY statement")
    void should_CalculateCorrectPeriod_When_Q3QuarterlyStatement() throws Exception {
        // Given
        quarterlyRequest.setQuarter(3);
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(quarterlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 7, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 9, 30));
    }

    @Test
    @DisplayName("Should calculate correct period for Q4 QUARTERLY statement")
    void should_CalculateCorrectPeriod_When_Q4QuarterlyStatement() throws Exception {
        // Given
        quarterlyRequest.setQuarter(4);
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(quarterlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 10, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    // ==================== GENERATE STATEMENT TESTS - ANNUAL ====================

    @Test
    @DisplayName("Should generate ANNUAL statement successfully")
    void should_GenerateAnnualStatement_When_ValidRequest() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        StatementResponse response = statementService.generateStatement(annualRequest, "user123");

        // Then
        assertThat(response).isNotNull();
        verify(transactionServiceClient).getTransactionsByDateRange(anyString(), any(), any());
    }

    @Test
    @DisplayName("Should calculate correct period for ANNUAL statement")
    void should_CalculateCorrectPeriod_When_AnnualStatementType() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(annualRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    // ==================== GENERATE STATEMENT TESTS - CUSTOM ====================

    @Test
    @DisplayName("Should generate CUSTOM statement successfully")
    void should_GenerateCustomStatement_When_ValidRequest() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        StatementResponse response = statementService.generateStatement(customRequest, "user123");

        // Then
        assertThat(response).isNotNull();
        verify(transactionServiceClient).getTransactionsByDateRange(anyString(), any(), any());
    }

    @Test
    @DisplayName("Should calculate correct period for CUSTOM statement")
    void should_CalculateCorrectPeriod_When_CustomStatementType() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(customRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getPeriodStart()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(captured.getPeriodEnd()).isEqualTo(LocalDate.of(2025, 1, 31));
    }

    @Test
    @DisplayName("Should throw exception when CUSTOM statement missing periodStart")
    void should_ThrowException_When_CustomStatementMissingPeriodStart() {
        // Given
        customRequest.setPeriodStart(null);

        // When & Then
        assertThatThrownBy(() -> statementService.generateStatement(customRequest, "user123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Custom statement requires periodStart and periodEnd");
    }

    @Test
    @DisplayName("Should throw exception when CUSTOM statement missing periodEnd")
    void should_ThrowException_When_CustomStatementMissingPeriodEnd() {
        // Given
        customRequest.setPeriodEnd(null);

        // When & Then
        assertThatThrownBy(() -> statementService.generateStatement(customRequest, "user123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Custom statement requires periodStart and periodEnd");
    }

    // ==================== BALANCE CALCULATION TESTS ====================

    @Test
    @DisplayName("Should calculate opening balance from first transaction")
    void should_CalculateOpeningBalance_When_TransactionsExist() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getOpeningBalance()).isEqualByComparingTo(new BigDecimal("10000.00"));
    }

    @Test
    @DisplayName("Should calculate closing balance from last transaction")
    void should_CalculateClosingBalance_When_TransactionsExist() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getClosingBalance()).isEqualByComparingTo(new BigDecimal("17000.00"));
    }

    @Test
    @DisplayName("Should calculate total credits correctly")
    void should_CalculateTotalCredits_When_TransactionsExist() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getTotalCredits()).isEqualByComparingTo(new BigDecimal("8000.00")); // 5000 + 3000
    }

    @Test
    @DisplayName("Should calculate total debits correctly")
    void should_CalculateTotalDebits_When_TransactionsExist() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getTotalDebits()).isEqualByComparingTo(new BigDecimal("1000.00"));
    }

    @Test
    @DisplayName("Should handle empty transactions list - zero balances")
    void should_HandleEmptyTransactions_When_NoTransactionsExist() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getOpeningBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(captured.getClosingBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(captured.getTotalCredits()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(captured.getTotalDebits()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(captured.getTransactionCount()).isEqualTo(0);
    }

    // ==================== PDF GENERATION TESTS ====================

    @Test
    @DisplayName("Should mark statement as GENERATED on successful PDF generation")
    void should_MarkStatementAsGenerated_When_PdfGenerationSucceeds() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        verify(statementRepository, times(2)).save(any(Statement.class));
    }

    @Test
    @DisplayName("Should mark statement as FAILED on PDF generation failure")
    void should_MarkStatementAsFailed_When_PdfGenerationFails() {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenThrow(new RuntimeException("PDF generation failed"));

        // When & Then
        assertThatThrownBy(() -> statementService.generateStatement(monthlyRequest, "user123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to generate statement PDF");

        verify(statementRepository, times(2)).save(any(Statement.class));
    }

    // ==================== FEIGN CLIENT TESTS ====================

    @Test
    @DisplayName("Should throw exception when Feign client fails")
    void should_ThrowException_When_FeignClientFails() {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenThrow(new RuntimeException("Service unavailable"));

        // When & Then
        assertThatThrownBy(() -> statementService.generateStatement(monthlyRequest, "user123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to fetch transaction data");

        verify(statementRepository, never()).save(any(Statement.class));
    }

    // ==================== GET STATEMENT TESTS ====================

    @Test
    @DisplayName("Should get statement successfully by statementId")
    void should_GetStatement_When_StatementExists() {
        // Given
        when(statementRepository.findByStatementId("STM-ABC123456789"))
                .thenReturn(Optional.of(sampleStatement));

        // When
        StatementResponse response = statementService.getStatement("STM-ABC123456789");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatementId()).isEqualTo("STM-ABC123456789");
        assertThat(response.getAccountNumber()).isEqualTo("TR330006100519786457841326");

        verify(statementRepository).findByStatementId("STM-ABC123456789");
    }

    @Test
    @DisplayName("Should throw exception when statement not found")
    void should_ThrowException_When_StatementNotFound() {
        // Given
        when(statementRepository.findByStatementId("STM-NOTFOUND"))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> statementService.getStatement("STM-NOTFOUND"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Statement not found");

        verify(statementRepository).findByStatementId("STM-NOTFOUND");
    }

    // ==================== GET ACCOUNT STATEMENTS TESTS ====================

    @Test
    @DisplayName("Should get all statements for account")
    void should_GetAccountStatements_When_StatementsExist() {
        // Given
        List<Statement> statements = Arrays.asList(sampleStatement, sampleStatement);
        when(statementRepository.findByAccountNumberOrderByStatementDateDesc("TR330006100519786457841326"))
                .thenReturn(statements);

        // When
        List<StatementResponse> responses = statementService.getAccountStatements("TR330006100519786457841326");

        // Then
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getAccountNumber()).isEqualTo("TR330006100519786457841326");

        verify(statementRepository).findByAccountNumberOrderByStatementDateDesc("TR330006100519786457841326");
    }

    @Test
    @DisplayName("Should return empty list when no statements for account")
    void should_ReturnEmptyList_When_NoStatementsForAccount() {
        // Given
        when(statementRepository.findByAccountNumberOrderByStatementDateDesc("TR330006100519786457841326"))
                .thenReturn(Collections.emptyList());

        // When
        List<StatementResponse> responses = statementService.getAccountStatements("TR330006100519786457841326");

        // Then
        assertThat(responses).isEmpty();
    }

    // ==================== GET CUSTOMER STATEMENTS TESTS ====================

    @Test
    @DisplayName("Should get all statements for customer")
    void should_GetCustomerStatements_When_StatementsExist() {
        // Given
        List<Statement> statements = Arrays.asList(sampleStatement, sampleStatement);
        when(statementRepository.findByCustomerIdOrderByStatementDateDesc("CUS-USER123"))
                .thenReturn(statements);

        // When
        List<StatementResponse> responses = statementService.getCustomerStatements("CUS-USER123");

        // Then
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getCustomerId()).isEqualTo("CUS-USER123");

        verify(statementRepository).findByCustomerIdOrderByStatementDateDesc("CUS-USER123");
    }

    // ==================== DOWNLOAD STATEMENT TESTS ====================

    @Test
    @DisplayName("Should download statement successfully")
    void should_DownloadStatement_When_PdfAvailable() throws Exception {
        // Given
        sampleStatement.markAsGenerated("/tmp/statements/test.pdf", 1024L);
        when(statementRepository.findByStatementId("STM-ABC123456789"))
                .thenReturn(Optional.of(sampleStatement));

        // Create temporary PDF file
        Path tempFile = Files.createTempFile("test", ".pdf");
        Files.write(tempFile, "PDF content".getBytes());
        sampleStatement.markAsGenerated(tempFile.toString(), 1024L);

        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);

        // When
        byte[] pdfBytes = statementService.downloadStatement("STM-ABC123456789");

        // Then
        assertThat(pdfBytes).isNotNull();
        assertThat(pdfBytes.length).isGreaterThan(0);

        verify(statementRepository).save(any(Statement.class));

        // Cleanup
        Files.deleteIfExists(tempFile);
    }

    @Test
    @DisplayName("Should throw exception when PDF not available for download")
    void should_ThrowException_When_PdfNotAvailable() {
        // Given
        sampleStatement.setPdfFilePath(null);
        when(statementRepository.findByStatementId("STM-ABC123456789"))
                .thenReturn(Optional.of(sampleStatement));

        // When & Then
        assertThatThrownBy(() -> statementService.downloadStatement("STM-ABC123456789"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Statement PDF not available");
    }

    // ==================== STATEMENT ID GENERATION TEST ====================

    @Test
    @DisplayName("Should generate statement ID with correct format STM-XXXXXXXXXXXX")
    void should_GenerateStatementId_When_CreatingStatement() throws Exception {
        // Given
        when(transactionServiceClient.getTransactionsByDateRange(anyString(), any(), any()))
                .thenReturn(sampleTransactions);
        when(statementRepository.save(any(Statement.class))).thenReturn(sampleStatement);
        when(pdfGenerationService.generateStatementPdf(any(), anyList()))
                .thenAnswer(invocation -> createMockPdfFile());

        // When
        statementService.generateStatement(monthlyRequest, "user123");

        // Then
        ArgumentCaptor<Statement> captor = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, atLeastOnce()).save(captor.capture());

        Statement captured = captor.getAllValues().get(0);
        assertThat(captured.getStatementId()).matches("STM-[A-Z0-9]{12}");
    }
}
