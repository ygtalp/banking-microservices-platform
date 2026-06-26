package com.banking.transaction.event;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.TransactionType;
import com.banking.transaction.service.TransactionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionEventConsumer Unit Tests")
class TransactionEventConsumerTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private TransactionEventConsumer transactionEventConsumer;

    private ObjectMapper realObjectMapper;

    @BeforeEach
    void setUp() {
        realObjectMapper = new ObjectMapper();
    }

    // ==================== handleAccountCreated() Tests ====================

    @Test
    @DisplayName("Should record opening balance transaction for new account")
    void shouldRecordOpeningBalanceForNewAccount() throws JsonProcessingException {
        // Arrange
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountNumber("ACC-123456")
                .iban("TR330006100519786457841326")
                .customerName("John Doe")
                .accountType("CHECKING")
                .balance(new BigDecimal("1000.00"))
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountCreatedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleAccountCreated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(transactionCaptor.capture());
        Transaction recordedTransaction = transactionCaptor.getValue();

        assertEquals("ACC-123456", recordedTransaction.getAccountNumber());
        assertEquals(TransactionType.OPENING_BALANCE, recordedTransaction.getTransactionType());
        assertEquals(0, new BigDecimal("1000.00").compareTo(recordedTransaction.getAmount()));
        assertEquals("TRY", recordedTransaction.getCurrency());
        assertEquals(0, BigDecimal.ZERO.compareTo(recordedTransaction.getBalanceBefore()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(recordedTransaction.getBalanceAfter()));
        assertEquals(TransactionStatus.COMPLETED, recordedTransaction.getStatus());
        assertEquals("Opening balance for new account", recordedTransaction.getDescription());
    }

    @Test
    @DisplayName("Should not record opening balance when balance is zero")
    void shouldNotRecordOpeningBalanceWhenBalanceIsZero() throws JsonProcessingException {
        // Arrange
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountNumber("ACC-123456")
                .balance(BigDecimal.ZERO)
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountCreatedEvent.class)).thenReturn(event);

        // Act
        transactionEventConsumer.handleAccountCreated(eventJson);

        // Assert
        verify(transactionService, never()).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should not record opening balance when balance is negative")
    void shouldNotRecordOpeningBalanceWhenBalanceIsNegative() throws JsonProcessingException {
        // Arrange
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountNumber("ACC-123456")
                .balance(new BigDecimal("-100.00"))
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountCreatedEvent.class)).thenReturn(event);

        // Act
        transactionEventConsumer.handleAccountCreated(eventJson);

        // Assert
        verify(transactionService, never()).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should handle JSON parsing error in account.created event")
    void shouldHandleJsonParsingErrorInAccountCreated() throws JsonProcessingException {
        // Arrange
        String invalidJson = "{ invalid json }";
        when(objectMapper.readValue(invalidJson, AccountCreatedEvent.class))
                .thenThrow(new JsonProcessingException("Invalid JSON") {});

        // Act
        transactionEventConsumer.handleAccountCreated(invalidJson);

        // Assert
        verify(transactionService, never()).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should handle service exception in account.created event")
    void shouldHandleServiceExceptionInAccountCreated() throws JsonProcessingException {
        // Arrange
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountNumber("ACC-123456")
                .balance(new BigDecimal("1000.00"))
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountCreatedEvent.class)).thenReturn(event);
        when(transactionService.recordTransaction(any(Transaction.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Act
        transactionEventConsumer.handleAccountCreated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(any(Transaction.class));
    }

    // ==================== handleTransferCompleted() Tests ====================

    @Test
    @DisplayName("Should record both debit and credit transactions for transfer")
    void shouldRecordBothTransactionsForTransfer() throws JsonProcessingException {
        // Arrange
        TransferCompletedEvent event = TransferCompletedEvent.builder()
                .transferReference("TRF-123456")
                .fromAccountNumber("ACC-001")
                .toAccountNumber("ACC-002")
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .debitTransactionId("TXN-DEBIT")
                .creditTransactionId("TXN-CREDIT")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, TransferCompletedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleTransferCompleted(eventJson);

        // Assert
        verify(transactionService, times(2)).recordTransaction(transactionCaptor.capture());

        Transaction debitTransaction = transactionCaptor.getAllValues().get(0);
        Transaction creditTransaction = transactionCaptor.getAllValues().get(1);

        // Verify debit transaction
        assertEquals("ACC-001", debitTransaction.getAccountNumber());
        assertEquals(TransactionType.TRANSFER_DEBIT, debitTransaction.getTransactionType());
        assertEquals(0, new BigDecimal("500.00").compareTo(debitTransaction.getAmount()));
        assertEquals("TRY", debitTransaction.getCurrency());
        assertEquals("TRF-123456", debitTransaction.getReference());
        assertEquals("ACC-001", debitTransaction.getSourceAccount());
        assertEquals("ACC-002", debitTransaction.getDestinationAccount());
        assertEquals("Transfer to ACC-002", debitTransaction.getDescription());
        assertEquals(TransactionStatus.COMPLETED, debitTransaction.getStatus());

        // Verify credit transaction
        assertEquals("ACC-002", creditTransaction.getAccountNumber());
        assertEquals(TransactionType.TRANSFER_CREDIT, creditTransaction.getTransactionType());
        assertEquals(0, new BigDecimal("500.00").compareTo(creditTransaction.getAmount()));
        assertEquals("TRY", creditTransaction.getCurrency());
        assertEquals("TRF-123456", creditTransaction.getReference());
        assertEquals("ACC-001", creditTransaction.getSourceAccount());
        assertEquals("ACC-002", creditTransaction.getDestinationAccount());
        assertEquals("Transfer from ACC-001", creditTransaction.getDescription());
        assertEquals(TransactionStatus.COMPLETED, creditTransaction.getStatus());
    }

    @Test
    @DisplayName("Should handle large transfer amounts")
    void shouldHandleLargeTransferAmounts() throws JsonProcessingException {
        // Arrange
        TransferCompletedEvent event = TransferCompletedEvent.builder()
                .transferReference("TRF-BIG")
                .fromAccountNumber("ACC-001")
                .toAccountNumber("ACC-002")
                .amount(new BigDecimal("999999.99"))
                .currency("USD")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, TransferCompletedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleTransferCompleted(eventJson);

        // Assert
        verify(transactionService, times(2)).recordTransaction(transactionCaptor.capture());

        Transaction debitTransaction = transactionCaptor.getAllValues().get(0);
        Transaction creditTransaction = transactionCaptor.getAllValues().get(1);

        assertEquals(0, new BigDecimal("999999.99").compareTo(debitTransaction.getAmount()));
        assertEquals(0, new BigDecimal("999999.99").compareTo(creditTransaction.getAmount()));
        assertEquals("USD", debitTransaction.getCurrency());
        assertEquals("USD", creditTransaction.getCurrency());
    }

    @Test
    @DisplayName("Should handle JSON parsing error in transfer.completed event")
    void shouldHandleJsonParsingErrorInTransferCompleted() throws JsonProcessingException {
        // Arrange
        String invalidJson = "{ invalid json }";
        when(objectMapper.readValue(invalidJson, TransferCompletedEvent.class))
                .thenThrow(new JsonProcessingException("Invalid JSON") {});

        // Act
        transactionEventConsumer.handleTransferCompleted(invalidJson);

        // Assert
        verify(transactionService, never()).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should handle service exception in transfer.completed event")
    void shouldHandleServiceExceptionInTransferCompleted() throws JsonProcessingException {
        // Arrange
        TransferCompletedEvent event = TransferCompletedEvent.builder()
                .transferReference("TRF-123456")
                .fromAccountNumber("ACC-001")
                .toAccountNumber("ACC-002")
                .amount(new BigDecimal("500.00"))
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, TransferCompletedEvent.class)).thenReturn(event);
        when(transactionService.recordTransaction(any(Transaction.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Act
        transactionEventConsumer.handleTransferCompleted(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(any(Transaction.class));
    }

    // ==================== handleAccountBalanceUpdated() Tests ====================

    @Test
    @DisplayName("Should record credit transaction for balance update")
    void shouldRecordCreditTransactionForBalanceUpdate() throws JsonProcessingException {
        // Arrange
        AccountBalanceUpdatedEvent event = AccountBalanceUpdatedEvent.builder()
                .accountNumber("ACC-123456")
                .oldBalance(new BigDecimal("1000.00"))
                .newBalance(new BigDecimal("1500.00"))
                .currency("TRY")
                .transactionType("CREDIT")
                .amount(new BigDecimal("500.00"))
                .reference("REF-CREDIT")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountBalanceUpdatedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleAccountBalanceUpdated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(transactionCaptor.capture());
        Transaction recordedTransaction = transactionCaptor.getValue();

        assertEquals("ACC-123456", recordedTransaction.getAccountNumber());
        assertEquals(TransactionType.CREDIT, recordedTransaction.getTransactionType());
        assertEquals(0, new BigDecimal("500.00").compareTo(recordedTransaction.getAmount()));
        assertEquals("TRY", recordedTransaction.getCurrency());
        assertEquals(0, new BigDecimal("1000.00").compareTo(recordedTransaction.getBalanceBefore()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(recordedTransaction.getBalanceAfter()));
        assertEquals("REF-CREDIT", recordedTransaction.getReference());
        assertEquals("Balance update - CREDIT", recordedTransaction.getDescription());
        assertEquals(TransactionStatus.COMPLETED, recordedTransaction.getStatus());
    }

    @Test
    @DisplayName("Should record debit transaction for balance update")
    void shouldRecordDebitTransactionForBalanceUpdate() throws JsonProcessingException {
        // Arrange
        AccountBalanceUpdatedEvent event = AccountBalanceUpdatedEvent.builder()
                .accountNumber("ACC-123456")
                .oldBalance(new BigDecimal("1000.00"))
                .newBalance(new BigDecimal("700.00"))
                .currency("TRY")
                .transactionType("DEBIT")
                .amount(new BigDecimal("300.00"))
                .reference("REF-DEBIT")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountBalanceUpdatedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleAccountBalanceUpdated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(transactionCaptor.capture());
        Transaction recordedTransaction = transactionCaptor.getValue();

        assertEquals("ACC-123456", recordedTransaction.getAccountNumber());
        assertEquals(TransactionType.DEBIT, recordedTransaction.getTransactionType());
        assertEquals(0, new BigDecimal("300.00").compareTo(recordedTransaction.getAmount()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(recordedTransaction.getBalanceBefore()));
        assertEquals(0, new BigDecimal("700.00").compareTo(recordedTransaction.getBalanceAfter()));
        assertEquals("Balance update - DEBIT", recordedTransaction.getDescription());
    }

    @Test
    @DisplayName("Should handle unknown transaction type in balance update")
    void shouldHandleUnknownTransactionTypeInBalanceUpdate() throws JsonProcessingException {
        // Arrange
        AccountBalanceUpdatedEvent event = AccountBalanceUpdatedEvent.builder()
                .accountNumber("ACC-123456")
                .oldBalance(new BigDecimal("1000.00"))
                .newBalance(new BigDecimal("900.00"))
                .currency("TRY")
                .transactionType("UNKNOWN")
                .amount(new BigDecimal("100.00"))
                .reference("REF-UNKNOWN")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountBalanceUpdatedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleAccountBalanceUpdated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(transactionCaptor.capture());
        Transaction recordedTransaction = transactionCaptor.getValue();

        // Should default to DEBIT for non-CREDIT types
        assertEquals(TransactionType.DEBIT, recordedTransaction.getTransactionType());
    }

    @Test
    @DisplayName("Should handle JSON parsing error in balance.updated event")
    void shouldHandleJsonParsingErrorInBalanceUpdated() throws JsonProcessingException {
        // Arrange
        String invalidJson = "{ invalid json }";
        when(objectMapper.readValue(invalidJson, AccountBalanceUpdatedEvent.class))
                .thenThrow(new JsonProcessingException("Invalid JSON") {});

        // Act
        transactionEventConsumer.handleAccountBalanceUpdated(invalidJson);

        // Assert
        verify(transactionService, never()).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should handle service exception in balance.updated event")
    void shouldHandleServiceExceptionInBalanceUpdated() throws JsonProcessingException {
        // Arrange
        AccountBalanceUpdatedEvent event = AccountBalanceUpdatedEvent.builder()
                .accountNumber("ACC-123456")
                .oldBalance(new BigDecimal("1000.00"))
                .newBalance(new BigDecimal("1500.00"))
                .currency("TRY")
                .transactionType("CREDIT")
                .amount(new BigDecimal("500.00"))
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountBalanceUpdatedEvent.class)).thenReturn(event);
        when(transactionService.recordTransaction(any(Transaction.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Act
        transactionEventConsumer.handleAccountBalanceUpdated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(any(Transaction.class));
    }

    // ==================== Edge Cases Tests ====================

    @Test
    @DisplayName("Should handle minimal account created event")
    void shouldHandleMinimalAccountCreatedEvent() throws JsonProcessingException {
        // Arrange
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountNumber("ACC-MIN")
                .balance(new BigDecimal("0.01"))
                .currency("TRY")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, AccountCreatedEvent.class)).thenReturn(event);

        // Act
        transactionEventConsumer.handleAccountCreated(eventJson);

        // Assert
        verify(transactionService, times(1)).recordTransaction(any(Transaction.class));
    }

    @Test
    @DisplayName("Should handle transfer with different currencies")
    void shouldHandleTransferWithDifferentCurrencies() throws JsonProcessingException {
        // Arrange
        TransferCompletedEvent event = TransferCompletedEvent.builder()
                .transferReference("TRF-EUR")
                .fromAccountNumber("ACC-001")
                .toAccountNumber("ACC-002")
                .amount(new BigDecimal("100.00"))
                .currency("EUR")
                .build();

        String eventJson = realObjectMapper.writeValueAsString(event);
        when(objectMapper.readValue(eventJson, TransferCompletedEvent.class)).thenReturn(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        // Act
        transactionEventConsumer.handleTransferCompleted(eventJson);

        // Assert
        verify(transactionService, times(2)).recordTransaction(transactionCaptor.capture());
        assertEquals("EUR", transactionCaptor.getAllValues().get(0).getCurrency());
        assertEquals("EUR", transactionCaptor.getAllValues().get(1).getCurrency());
    }

    @Test
    @DisplayName("Should preserve reference across all event types")
    void shouldPreserveReferenceAcrossAllEventTypes() throws JsonProcessingException {
        // Test transfer with reference
        TransferCompletedEvent transferEvent = TransferCompletedEvent.builder()
                .transferReference("REF-TRANSFER")
                .fromAccountNumber("ACC-001")
                .toAccountNumber("ACC-002")
                .amount(new BigDecimal("100.00"))
                .currency("TRY")
                .build();

        String transferJson = realObjectMapper.writeValueAsString(transferEvent);
        when(objectMapper.readValue(transferJson, TransferCompletedEvent.class)).thenReturn(transferEvent);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);

        transactionEventConsumer.handleTransferCompleted(transferJson);

        verify(transactionService, times(2)).recordTransaction(transactionCaptor.capture());
        assertEquals("REF-TRANSFER", transactionCaptor.getAllValues().get(0).getReference());
        assertEquals("REF-TRANSFER", transactionCaptor.getAllValues().get(1).getReference());
    }
}
