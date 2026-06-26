package com.banking.transaction.controller;

import com.banking.transaction.dto.TransactionHistoryRequest;
import com.banking.transaction.dto.TransactionResponse;
import com.banking.transaction.dto.TransactionSummaryResponse;
import com.banking.transaction.exception.TransactionNotFoundException;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.TransactionType;
import com.banking.transaction.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TransactionController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class,
                org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration.class
        })
@DisplayName("TransactionController Integration Tests")
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService transactionService;

    @MockBean
    private com.banking.transaction.security.JwtTokenProvider jwtTokenProvider;

    @MockBean
    private com.banking.transaction.service.TokenBlacklistService tokenBlacklistService;

    @MockBean
    private com.banking.transaction.security.JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    private TransactionResponse testTransactionResponse;
    private String testAccountNumber;
    private String testTransactionId;

    @BeforeEach
    void setUp() {
        testAccountNumber = "1234567890";
        testTransactionId = "TXN-1234567890-5678";

        testTransactionResponse = TransactionResponse.builder()
                .transactionId(testTransactionId)
                .accountNumber(testAccountNumber)
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .balanceBefore(new BigDecimal("5000.00"))
                .balanceAfter(new BigDecimal("6000.00"))
                .description("Test transaction")
                .status(TransactionStatus.COMPLETED)
                .transactionDate(LocalDateTime.now())
                .build();
    }

    // ==================== GET /transactions/{transactionId} Tests ====================

    @Test
    @DisplayName("Should get transaction by ID successfully - 200 OK")
    void shouldGetTransactionByIdSuccessfully() throws Exception {
        // Arrange
        when(transactionService.getTransactionById(testTransactionId))
                .thenReturn(testTransactionResponse);

        // Act & Assert
        mockMvc.perform(get("/transactions/{transactionId}", testTransactionId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.transactionId").value(testTransactionId))
                .andExpect(jsonPath("$.accountNumber").value(testAccountNumber))
                .andExpect(jsonPath("$.transactionType").value("CREDIT"))
                .andExpect(jsonPath("$.amount").value(1000.00))
                .andExpect(jsonPath("$.currency").value("TRY"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("Should return 404 when transaction not found")
    void shouldReturn404WhenTransactionNotFound() throws Exception {
        // Arrange
        when(transactionService.getTransactionById(testTransactionId))
                .thenThrow(new TransactionNotFoundException("Transaction not found: " + testTransactionId));

        // Act & Assert
        mockMvc.perform(get("/transactions/{transactionId}", testTransactionId))
                .andExpect(status().isNotFound());
    }

    // ==================== POST /transactions/history Tests ====================

    @Test
    @DisplayName("Should get transaction history successfully - 200 OK")
    void shouldGetTransactionHistorySuccessfully() throws Exception {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .page(0)
                .size(20)
                .build();

        Page<TransactionResponse> responsePage = new PageImpl<>(Arrays.asList(testTransactionResponse),
                PageRequest.of(0, 20), 1);
        when(transactionService.getTransactionHistory(any(TransactionHistoryRequest.class)))
                .thenReturn(responsePage);

        // Act & Assert
        mockMvc.perform(post("/transactions/history")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].transactionId").value(testTransactionId))
                .andExpect(jsonPath("$.content[0].accountNumber").value(testAccountNumber));
    }

    @Test
    @DisplayName("Should handle empty transaction history")
    void shouldHandleEmptyTransactionHistory() throws Exception {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .build();

        Page<TransactionResponse> emptyPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 20), 0);
        when(transactionService.getTransactionHistory(any(TransactionHistoryRequest.class)))
                .thenReturn(emptyPage);

        // Act & Assert
        mockMvc.perform(post("/transactions/history")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("Should filter transaction history by type")
    void shouldFilterTransactionHistoryByType() throws Exception {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .transactionType(TransactionType.CREDIT)
                .build();

        Page<TransactionResponse> responsePage = new PageImpl<>(Arrays.asList(testTransactionResponse),
                PageRequest.of(0, 20), 1);
        when(transactionService.getTransactionHistory(any(TransactionHistoryRequest.class)))
                .thenReturn(responsePage);

        // Act & Assert
        mockMvc.perform(post("/transactions/history")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].transactionType").value("CREDIT"));
    }

    // ==================== GET /transactions/account/{accountNumber} Tests ====================

    @Test
    @DisplayName("Should get account transactions with default pagination")
    void shouldGetAccountTransactionsWithDefaultPagination() throws Exception {
        // Arrange
        Page<TransactionResponse> responsePage = new PageImpl<>(Arrays.asList(testTransactionResponse),
                PageRequest.of(0, 20), 1);
        when(transactionService.getAccountTransactions(testAccountNumber, 0, 20))
                .thenReturn(responsePage);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}", testAccountNumber))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].accountNumber").value(testAccountNumber));
    }

    @Test
    @DisplayName("Should get account transactions with custom pagination")
    void shouldGetAccountTransactionsWithCustomPagination() throws Exception {
        // Arrange
        Page<TransactionResponse> responsePage = new PageImpl<>(Arrays.asList(testTransactionResponse),
                PageRequest.of(1, 10), 11);
        when(transactionService.getAccountTransactions(testAccountNumber, 1, 10))
                .thenReturn(responsePage);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}", testAccountNumber)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    @DisplayName("Should handle empty account transactions")
    void shouldHandleEmptyAccountTransactions() throws Exception {
        // Arrange
        Page<TransactionResponse> emptyPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 20), 0);
        when(transactionService.getAccountTransactions(testAccountNumber, 0, 20))
                .thenReturn(emptyPage);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}", testAccountNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // ==================== GET /transactions/account/{accountNumber}/date-range Tests ====================

    @Test
    @DisplayName("Should get transactions by date range successfully")
    void shouldGetTransactionsByDateRangeSuccessfully() throws Exception {
        // Arrange
        LocalDateTime startDate = LocalDateTime.now().minusDays(7);
        LocalDateTime endDate = LocalDateTime.now();
        List<TransactionResponse> transactions = Arrays.asList(testTransactionResponse);

        when(transactionService.getTransactionsByDateRange(
                eq(testAccountNumber), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(transactions);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}/date-range", testAccountNumber)
                        .param("startDate", startDate.toString())
                        .param("endDate", endDate.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].transactionId").value(testTransactionId));
    }

    @Test
    @DisplayName("Should return empty list when no transactions in date range")
    void shouldReturnEmptyListWhenNoTransactionsInDateRange() throws Exception {
        // Arrange
        LocalDateTime startDate = LocalDateTime.now().minusDays(7);
        LocalDateTime endDate = LocalDateTime.now();

        when(transactionService.getTransactionsByDateRange(
                eq(testAccountNumber), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Arrays.asList());

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}/date-range", testAccountNumber)
                        .param("startDate", startDate.toString())
                        .param("endDate", endDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ==================== GET /transactions/account/{accountNumber}/summary Tests ====================

    @Test
    @DisplayName("Should get transaction summary successfully")
    void shouldGetTransactionSummarySuccessfully() throws Exception {
        // Arrange
        TransactionSummaryResponse summary = TransactionSummaryResponse.builder()
                .accountNumber(testAccountNumber)
                .totalTransactions(10L)
                .totalCredits(new BigDecimal("5000.00"))
                .totalDebits(new BigDecimal("2000.00"))
                .netAmount(new BigDecimal("3000.00"))
                .currency("TRY")
                .build();

        when(transactionService.getTransactionSummary(testAccountNumber))
                .thenReturn(summary);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}/summary", testAccountNumber))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(testAccountNumber))
                .andExpect(jsonPath("$.totalTransactions").value(10))
                .andExpect(jsonPath("$.totalCredits").value(5000.00))
                .andExpect(jsonPath("$.totalDebits").value(2000.00))
                .andExpect(jsonPath("$.netAmount").value(3000.00))
                .andExpect(jsonPath("$.currency").value("TRY"));
    }

    @Test
    @DisplayName("Should handle summary for account with no transactions")
    void shouldHandleSummaryForAccountWithNoTransactions() throws Exception {
        // Arrange
        TransactionSummaryResponse summary = TransactionSummaryResponse.builder()
                .accountNumber(testAccountNumber)
                .totalTransactions(0L)
                .totalCredits(BigDecimal.ZERO)
                .totalDebits(BigDecimal.ZERO)
                .netAmount(BigDecimal.ZERO)
                .currency("TRY")
                .build();

        when(transactionService.getTransactionSummary(testAccountNumber))
                .thenReturn(summary);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}/summary", testAccountNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTransactions").value(0))
                .andExpect(jsonPath("$.totalCredits").value(0.00))
                .andExpect(jsonPath("$.totalDebits").value(0.00))
                .andExpect(jsonPath("$.netAmount").value(0.00));
    }

    // ==================== GET /transactions/reference/{reference} Tests ====================

    @Test
    @DisplayName("Should get transactions by reference successfully")
    void shouldGetTransactionsByReferenceSuccessfully() throws Exception {
        // Arrange
        String reference = "TRF-123456";
        List<TransactionResponse> transactions = Arrays.asList(testTransactionResponse);

        when(transactionService.getTransactionsByReference(reference))
                .thenReturn(transactions);

        // Act & Assert
        mockMvc.perform(get("/transactions/reference/{reference}", reference))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].transactionId").value(testTransactionId));
    }

    @Test
    @DisplayName("Should return empty list when no transactions with reference")
    void shouldReturnEmptyListWhenNoTransactionsWithReference() throws Exception {
        // Arrange
        String reference = "UNKNOWN-REF";

        when(transactionService.getTransactionsByReference(reference))
                .thenReturn(Arrays.asList());

        // Act & Assert
        mockMvc.perform(get("/transactions/reference/{reference}", reference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Should return multiple transactions for same reference")
    void shouldReturnMultipleTransactionsForSameReference() throws Exception {
        // Arrange
        String reference = "TRF-SHARED";
        TransactionResponse debitTransaction = TransactionResponse.builder()
                .transactionId("TXN-DEBIT")
                .accountNumber("ACC-001")
                .transactionType(TransactionType.TRANSFER_DEBIT)
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .reference(reference)
                .build();

        TransactionResponse creditTransaction = TransactionResponse.builder()
                .transactionId("TXN-CREDIT")
                .accountNumber("ACC-002")
                .transactionType(TransactionType.TRANSFER_CREDIT)
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .reference(reference)
                .build();

        when(transactionService.getTransactionsByReference(reference))
                .thenReturn(Arrays.asList(debitTransaction, creditTransaction));

        // Act & Assert
        mockMvc.perform(get("/transactions/reference/{reference}", reference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].transactionId").value("TXN-DEBIT"))
                .andExpect(jsonPath("$[1].transactionId").value("TXN-CREDIT"));
    }

    // ==================== Edge Cases Tests ====================

    @Test
    @DisplayName("Should handle special characters in account number")
    void shouldHandleSpecialCharactersInAccountNumber() throws Exception {
        // Arrange
        String specialAccountNumber = "ACC-123-456";
        Page<TransactionResponse> responsePage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 20), 0);
        when(transactionService.getAccountTransactions(specialAccountNumber, 0, 20))
                .thenReturn(responsePage);

        // Act & Assert
        mockMvc.perform(get("/transactions/account/{accountNumber}", specialAccountNumber))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should validate pagination parameters")
    void shouldValidatePaginationParameters() throws Exception {
        // Arrange
        Page<TransactionResponse> responsePage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 20), 0);
        when(transactionService.getAccountTransactions(testAccountNumber, 0, 20))
                .thenReturn(responsePage);

        // Act & Assert - Test with default values
        mockMvc.perform(get("/transactions/account/{accountNumber}", testAccountNumber))
                .andExpect(status().isOk());

        // Test with custom values
        Page<TransactionResponse> responsePage2 = new PageImpl<>(Collections.emptyList(), PageRequest.of(5, 50), 0);
        when(transactionService.getAccountTransactions(testAccountNumber, 5, 50))
                .thenReturn(responsePage2);

        mockMvc.perform(get("/transactions/account/{accountNumber}", testAccountNumber)
                        .param("page", "5")
                        .param("size", "50"))
                .andExpect(status().isOk());
    }
}
