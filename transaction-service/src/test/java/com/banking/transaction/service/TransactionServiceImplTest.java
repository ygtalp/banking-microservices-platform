package com.banking.transaction.service;

import com.banking.transaction.dto.TransactionHistoryRequest;
import com.banking.transaction.dto.TransactionResponse;
import com.banking.transaction.dto.TransactionSummaryResponse;
import com.banking.transaction.exception.TransactionNotFoundException;
import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.TransactionType;
import com.banking.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService Unit Tests")
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private Transaction testTransaction;
    private String testAccountNumber;
    private String testTransactionId;

    @BeforeEach
    void setUp() {
        testAccountNumber = "1234567890";
        testTransactionId = "TXN-1234567890-5678";

        testTransaction = Transaction.builder()
                .id(1L)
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

    // ==================== recordTransaction() Tests ====================

    @Test
    @DisplayName("Should record transaction successfully")
    void shouldRecordTransactionSuccessfully() {
        // Arrange
        when(transactionRepository.save(any(Transaction.class))).thenReturn(testTransaction);

        // Act
        Transaction result = transactionService.recordTransaction(testTransaction);

        // Assert
        assertNotNull(result);
        assertEquals(testTransactionId, result.getTransactionId());
        assertEquals(testAccountNumber, result.getAccountNumber());
        verify(transactionRepository, times(1)).save(testTransaction);
    }

    @Test
    @DisplayName("Should save transaction with all fields correctly")
    void shouldSaveTransactionWithAllFields() {
        // Arrange
        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(testTransaction);

        // Act
        transactionService.recordTransaction(testTransaction);

        // Assert
        verify(transactionRepository).save(transactionCaptor.capture());
        Transaction saved = transactionCaptor.getValue();
        assertEquals(testAccountNumber, saved.getAccountNumber());
        assertEquals(TransactionType.CREDIT, saved.getTransactionType());
        assertEquals(0, new BigDecimal("1000.00").compareTo(saved.getAmount()));
    }

    @Test
    @DisplayName("Should handle BigDecimal precision correctly")
    void shouldHandleBigDecimalPrecisionCorrectly() {
        // Arrange
        Transaction preciseTransaction = Transaction.builder()
                .accountNumber(testAccountNumber)
                .amount(new BigDecimal("123.45"))
                .balanceBefore(new BigDecimal("1000.00"))
                .balanceAfter(new BigDecimal("1123.45"))
                .transactionType(TransactionType.CREDIT)
                .status(TransactionStatus.COMPLETED)
                .currency("TRY")
                .build();

        when(transactionRepository.save(any(Transaction.class))).thenReturn(preciseTransaction);

        // Act
        Transaction result = transactionService.recordTransaction(preciseTransaction);

        // Assert
        assertEquals(0, new BigDecimal("123.45").compareTo(result.getAmount()));
        assertEquals(0, new BigDecimal("1123.45").compareTo(result.getBalanceAfter()));
    }

    // ==================== getTransactionById() Tests ====================

    @Test
    @DisplayName("Should get transaction by ID successfully")
    void shouldGetTransactionByIdSuccessfully() {
        // Arrange
        when(transactionRepository.findByTransactionId(testTransactionId))
                .thenReturn(Optional.of(testTransaction));

        // Act
        TransactionResponse result = transactionService.getTransactionById(testTransactionId);

        // Assert
        assertNotNull(result);
        assertEquals(testTransactionId, result.getTransactionId());
        assertEquals(testAccountNumber, result.getAccountNumber());
        assertEquals(TransactionType.CREDIT, result.getTransactionType());
        verify(transactionRepository, times(1)).findByTransactionId(testTransactionId);
    }

    @Test
    @DisplayName("Should throw TransactionNotFoundException when transaction not found")
    void shouldThrowExceptionWhenTransactionNotFound() {
        // Arrange
        when(transactionRepository.findByTransactionId(testTransactionId))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(TransactionNotFoundException.class, () ->
                transactionService.getTransactionById(testTransactionId));
        verify(transactionRepository, times(1)).findByTransactionId(testTransactionId);
    }

    @Test
    @DisplayName("Should map all transaction fields to response")
    void shouldMapAllFieldsToResponse() {
        // Arrange
        Transaction fullTransaction = Transaction.builder()
                .transactionId(testTransactionId)
                .accountNumber(testAccountNumber)
                .transactionType(TransactionType.TRANSFER_DEBIT)
                .amount(new BigDecimal("500.00"))
                .currency("USD")
                .balanceBefore(new BigDecimal("2000.00"))
                .balanceAfter(new BigDecimal("1500.00"))
                .reference("REF-123")
                .description("Transfer to John")
                .status(TransactionStatus.COMPLETED)
                .sourceAccount("ACC-001")
                .destinationAccount("ACC-002")
                .transactionDate(LocalDateTime.now())
                .build();

        when(transactionRepository.findByTransactionId(testTransactionId))
                .thenReturn(Optional.of(fullTransaction));

        // Act
        TransactionResponse result = transactionService.getTransactionById(testTransactionId);

        // Assert
        assertEquals(testTransactionId, result.getTransactionId());
        assertEquals(testAccountNumber, result.getAccountNumber());
        assertEquals(TransactionType.TRANSFER_DEBIT, result.getTransactionType());
        assertEquals(0, new BigDecimal("500.00").compareTo(result.getAmount()));
        assertEquals("USD", result.getCurrency());
        assertEquals("REF-123", result.getReference());
        assertEquals("Transfer to John", result.getDescription());
        assertEquals(TransactionStatus.COMPLETED, result.getStatus());
        assertEquals("ACC-001", result.getSourceAccount());
        assertEquals("ACC-002", result.getDestinationAccount());
        assertNotNull(result.getTransactionDate());
    }

    // ==================== getTransactionHistory() Tests ====================

    @Test
    @DisplayName("Should get transaction history with pagination")
    void shouldGetTransactionHistoryWithPagination() {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .page(0)
                .size(20)
                .build();

        Page<Transaction> transactionPage = new PageImpl<>(Arrays.asList(testTransaction));
        when(transactionRepository.findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                any(), any(Pageable.class)))
                .thenReturn(transactionPage);

        // Act
        Page<TransactionResponse> result = transactionService.getTransactionHistory(request);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(testTransactionId, result.getContent().get(0).getTransactionId());
    }

    @Test
    @DisplayName("Should use default pagination values when not provided")
    void shouldUseDefaultPaginationValues() {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .build();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        Page<Transaction> transactionPage = new PageImpl<>(Arrays.asList(testTransaction));
        when(transactionRepository.findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                any(), any(Pageable.class)))
                .thenReturn(transactionPage);

        // Act
        transactionService.getTransactionHistory(request);

        // Assert
        verify(transactionRepository).findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                any(), pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    @Test
    @DisplayName("Should use default date range when not provided")
    void shouldUseDefaultDateRangeWhenNotProvided() {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .build();

        ArgumentCaptor<LocalDateTime> startDateCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endDateCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        Page<Transaction> transactionPage = new PageImpl<>(Arrays.asList(testTransaction));
        when(transactionRepository.findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                any(), any(Pageable.class)))
                .thenReturn(transactionPage);

        // Act
        transactionService.getTransactionHistory(request);

        // Assert
        verify(transactionRepository).findByAccountAndDateRangeAndType(
                anyString(), startDateCaptor.capture(), endDateCaptor.capture(),
                any(), any(Pageable.class));

        LocalDateTime startDate = startDateCaptor.getValue();
        LocalDateTime endDate = endDateCaptor.getValue();

        assertNotNull(startDate);
        assertNotNull(endDate);
        assertTrue(startDate.isBefore(endDate));
    }

    @Test
    @DisplayName("Should filter by transaction type when provided")
    void shouldFilterByTransactionTypeWhenProvided() {
        // Arrange
        TransactionHistoryRequest request = TransactionHistoryRequest.builder()
                .accountNumber(testAccountNumber)
                .transactionType(TransactionType.CREDIT)
                .build();

        ArgumentCaptor<TransactionType> typeCaptor = ArgumentCaptor.forClass(TransactionType.class);
        Page<Transaction> transactionPage = new PageImpl<>(Arrays.asList(testTransaction));
        when(transactionRepository.findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                any(), any(Pageable.class)))
                .thenReturn(transactionPage);

        // Act
        transactionService.getTransactionHistory(request);

        // Assert
        verify(transactionRepository).findByAccountAndDateRangeAndType(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class),
                typeCaptor.capture(), any(Pageable.class));

        assertEquals(TransactionType.CREDIT, typeCaptor.getValue());
    }

    // ==================== getAccountTransactions() Tests ====================

    @Test
    @DisplayName("Should get account transactions with pagination")
    void shouldGetAccountTransactionsWithPagination() {
        // Arrange
        Page<Transaction> transactionPage = new PageImpl<>(Arrays.asList(testTransaction));
        when(transactionRepository.findByAccountNumberOrderByTransactionDateDesc(
                eq(testAccountNumber), any(Pageable.class)))
                .thenReturn(transactionPage);

        // Act
        Page<TransactionResponse> result = transactionService
                .getAccountTransactions(testAccountNumber, 0, 20);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(testTransactionId, result.getContent().get(0).getTransactionId());
        verify(transactionRepository, times(1))
                .findByAccountNumberOrderByTransactionDateDesc(eq(testAccountNumber), any(Pageable.class));
    }

    @Test
    @DisplayName("Should return empty page when no transactions found")
    void shouldReturnEmptyPageWhenNoTransactionsFound() {
        // Arrange
        Page<Transaction> emptyPage = Page.empty();
        when(transactionRepository.findByAccountNumberOrderByTransactionDateDesc(
                eq(testAccountNumber), any(Pageable.class)))
                .thenReturn(emptyPage);

        // Act
        Page<TransactionResponse> result = transactionService
                .getAccountTransactions(testAccountNumber, 0, 20);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        assertTrue(result.getContent().isEmpty());
    }

    // ==================== getTransactionsByDateRange() Tests ====================

    @Test
    @DisplayName("Should get transactions by date range")
    void shouldGetTransactionsByDateRange() {
        // Arrange
        LocalDateTime startDate = LocalDateTime.now().minusDays(7);
        LocalDateTime endDate = LocalDateTime.now();
        List<Transaction> transactions = Arrays.asList(testTransaction);

        when(transactionRepository.findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc(
                testAccountNumber, startDate, endDate))
                .thenReturn(transactions);

        // Act
        List<TransactionResponse> result = transactionService
                .getTransactionsByDateRange(testAccountNumber, startDate, endDate);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testTransactionId, result.get(0).getTransactionId());
        verify(transactionRepository, times(1))
                .findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc(
                        testAccountNumber, startDate, endDate);
    }

    @Test
    @DisplayName("Should return empty list when no transactions in date range")
    void shouldReturnEmptyListWhenNoTransactionsInDateRange() {
        // Arrange
        LocalDateTime startDate = LocalDateTime.now().minusDays(7);
        LocalDateTime endDate = LocalDateTime.now();

        when(transactionRepository.findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc(
                testAccountNumber, startDate, endDate))
                .thenReturn(Arrays.asList());

        // Act
        List<TransactionResponse> result = transactionService
                .getTransactionsByDateRange(testAccountNumber, startDate, endDate);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ==================== getTransactionSummary() Tests ====================

    @Test
    @DisplayName("Should calculate transaction summary correctly")
    void shouldCalculateTransactionSummaryCorrectly() {
        // Arrange
        when(transactionRepository.countByAccountNumber(testAccountNumber)).thenReturn(10L);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.CREDIT))
                .thenReturn(new BigDecimal("5000.00"));
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.DEBIT))
                .thenReturn(new BigDecimal("2000.00"));
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_CREDIT))
                .thenReturn(new BigDecimal("1000.00"));
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_DEBIT))
                .thenReturn(new BigDecimal("500.00"));

        // Act
        TransactionSummaryResponse result = transactionService.getTransactionSummary(testAccountNumber);

        // Assert
        assertNotNull(result);
        assertEquals(testAccountNumber, result.getAccountNumber());
        assertEquals(10L, result.getTotalTransactions());
        assertEquals(0, new BigDecimal("6000.00").compareTo(result.getTotalCredits())); // 5000 + 1000
        assertEquals(0, new BigDecimal("2500.00").compareTo(result.getTotalDebits()));  // 2000 + 500
        assertEquals(0, new BigDecimal("3500.00").compareTo(result.getNetAmount()));    // 6000 - 2500
    }

    @Test
    @DisplayName("Should handle null amounts in summary calculation")
    void shouldHandleNullAmountsInSummary() {
        // Arrange
        when(transactionRepository.countByAccountNumber(testAccountNumber)).thenReturn(5L);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.CREDIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.DEBIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_CREDIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_DEBIT))
                .thenReturn(null);

        // Act
        TransactionSummaryResponse result = transactionService.getTransactionSummary(testAccountNumber);

        // Assert
        assertNotNull(result);
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalCredits()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalDebits()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getNetAmount()));
    }

    @Test
    @DisplayName("Should handle account with only credits")
    void shouldHandleAccountWithOnlyCredits() {
        // Arrange
        when(transactionRepository.countByAccountNumber(testAccountNumber)).thenReturn(3L);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.CREDIT))
                .thenReturn(new BigDecimal("3000.00"));
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.DEBIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_CREDIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_DEBIT))
                .thenReturn(null);

        // Act
        TransactionSummaryResponse result = transactionService.getTransactionSummary(testAccountNumber);

        // Assert
        assertEquals(0, new BigDecimal("3000.00").compareTo(result.getTotalCredits()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalDebits()));
        assertEquals(0, new BigDecimal("3000.00").compareTo(result.getNetAmount()));
    }

    @Test
    @DisplayName("Should handle account with only debits")
    void shouldHandleAccountWithOnlyDebits() {
        // Arrange
        when(transactionRepository.countByAccountNumber(testAccountNumber)).thenReturn(2L);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.CREDIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.DEBIT))
                .thenReturn(new BigDecimal("1500.00"));
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_CREDIT))
                .thenReturn(null);
        when(transactionRepository.sumAmountByAccountAndType(testAccountNumber, TransactionType.TRANSFER_DEBIT))
                .thenReturn(null);

        // Act
        TransactionSummaryResponse result = transactionService.getTransactionSummary(testAccountNumber);

        // Assert
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalCredits()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(result.getTotalDebits()));
        assertEquals(0, new BigDecimal("-1500.00").compareTo(result.getNetAmount()));
    }

    // ==================== getTransactionsByReference() Tests ====================

    @Test
    @DisplayName("Should get transactions by reference")
    void shouldGetTransactionsByReference() {
        // Arrange
        String reference = "TRF-123456";
        List<Transaction> transactions = Arrays.asList(testTransaction);

        when(transactionRepository.findByReference(reference))
                .thenReturn(transactions);

        // Act
        List<TransactionResponse> result = transactionService.getTransactionsByReference(reference);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testTransactionId, result.get(0).getTransactionId());
        verify(transactionRepository, times(1)).findByReference(reference);
    }

    @Test
    @DisplayName("Should return empty list when no transactions with reference")
    void shouldReturnEmptyListWhenNoTransactionsWithReference() {
        // Arrange
        String reference = "UNKNOWN-REF";
        when(transactionRepository.findByReference(reference))
                .thenReturn(Arrays.asList());

        // Act
        List<TransactionResponse> result = transactionService.getTransactionsByReference(reference);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should return multiple transactions for same reference")
    void shouldReturnMultipleTransactionsForSameReference() {
        // Arrange
        String reference = "TRF-SHARED";
        Transaction transaction1 = Transaction.builder()
                .transactionId("TXN-1")
                .accountNumber("ACC-001")
                .reference(reference)
                .transactionType(TransactionType.TRANSFER_DEBIT)
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction transaction2 = Transaction.builder()
                .transactionId("TXN-2")
                .accountNumber("ACC-002")
                .reference(reference)
                .transactionType(TransactionType.TRANSFER_CREDIT)
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .build();

        when(transactionRepository.findByReference(reference))
                .thenReturn(Arrays.asList(transaction1, transaction2));

        // Act
        List<TransactionResponse> result = transactionService.getTransactionsByReference(reference);

        // Assert
        assertEquals(2, result.size());
        assertEquals("TXN-1", result.get(0).getTransactionId());
        assertEquals("TXN-2", result.get(1).getTransactionId());
    }

    // ==================== Edge Cases Tests ====================

    @Test
    @DisplayName("Should handle large transaction amounts")
    void shouldHandleLargeTransactionAmounts() {
        // Arrange
        Transaction largeTransaction = Transaction.builder()
                .transactionId(testTransactionId)
                .accountNumber(testAccountNumber)
                .amount(new BigDecimal("999999999.99"))
                .balanceBefore(new BigDecimal("1000000000.00"))
                .balanceAfter(new BigDecimal("1999999999.99"))
                .transactionType(TransactionType.CREDIT)
                .status(TransactionStatus.COMPLETED)
                .currency("TRY")
                .build();

        when(transactionRepository.save(any(Transaction.class))).thenReturn(largeTransaction);

        // Act
        Transaction result = transactionService.recordTransaction(largeTransaction);

        // Assert
        assertEquals(0, new BigDecimal("999999999.99").compareTo(result.getAmount()));
    }

    @Test
    @DisplayName("Should handle all transaction types")
    void shouldHandleAllTransactionTypes() {
        // Test each transaction type
        for (TransactionType type : TransactionType.values()) {
            Transaction transaction = Transaction.builder()
                    .accountNumber(testAccountNumber)
                    .transactionType(type)
                    .amount(new BigDecimal("100.00"))
                    .currency("TRY")
                    .status(TransactionStatus.COMPLETED)
                    .build();

            when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);

            Transaction result = transactionService.recordTransaction(transaction);

            assertEquals(type, result.getTransactionType());
        }
    }

    @Test
    @DisplayName("Should handle all transaction statuses")
    void shouldHandleAllTransactionStatuses() {
        // Test each transaction status
        for (TransactionStatus status : TransactionStatus.values()) {
            Transaction transaction = Transaction.builder()
                    .accountNumber(testAccountNumber)
                    .transactionType(TransactionType.CREDIT)
                    .amount(new BigDecimal("100.00"))
                    .currency("TRY")
                    .status(status)
                    .build();

            when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);

            Transaction result = transactionService.recordTransaction(transaction);

            assertEquals(status, result.getStatus());
        }
    }
}
