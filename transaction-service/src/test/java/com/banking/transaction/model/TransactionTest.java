package com.banking.transaction.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Transaction Entity Tests")
class TransactionTest {

    // ==================== Builder Pattern Tests ====================

    @Test
    @DisplayName("Should create transaction using builder with all fields")
    void shouldCreateTransactionUsingBuilderWithAllFields() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .id(1L)
                .transactionId("TXN-1234567890-5678")
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .balanceBefore(new BigDecimal("5000.00"))
                .balanceAfter(new BigDecimal("6000.00"))
                .reference("REF-123")
                .description("Test transaction")
                .status(TransactionStatus.COMPLETED)
                .sourceAccount("ACC-001")
                .destinationAccount("ACC-002")
                .metadata("{\"key\":\"value\"}")
                .transactionDate(LocalDateTime.now())
                .build();

        // Assert
        assertNotNull(transaction);
        assertEquals(1L, transaction.getId());
        assertEquals("TXN-1234567890-5678", transaction.getTransactionId());
        assertEquals("ACC-123456", transaction.getAccountNumber());
        assertEquals(TransactionType.CREDIT, transaction.getTransactionType());
        assertEquals(0, new BigDecimal("1000.00").compareTo(transaction.getAmount()));
        assertEquals("TRY", transaction.getCurrency());
        assertEquals(0, new BigDecimal("5000.00").compareTo(transaction.getBalanceBefore()));
        assertEquals(0, new BigDecimal("6000.00").compareTo(transaction.getBalanceAfter()));
        assertEquals("REF-123", transaction.getReference());
        assertEquals("Test transaction", transaction.getDescription());
        assertEquals(TransactionStatus.COMPLETED, transaction.getStatus());
        assertEquals("ACC-001", transaction.getSourceAccount());
        assertEquals("ACC-002", transaction.getDestinationAccount());
        assertEquals("{\"key\":\"value\"}", transaction.getMetadata());
        assertNotNull(transaction.getTransactionDate());
    }

    @Test
    @DisplayName("Should create minimal transaction with required fields only")
    void shouldCreateMinimalTransactionWithRequiredFieldsOnly() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .build();

        // Assert
        assertNotNull(transaction);
        assertEquals("ACC-123456", transaction.getAccountNumber());
        assertEquals(TransactionType.CREDIT, transaction.getTransactionType());
        assertEquals(0, new BigDecimal("1000.00").compareTo(transaction.getAmount()));
        assertEquals("TRY", transaction.getCurrency());
        assertEquals(TransactionStatus.COMPLETED, transaction.getStatus());
        assertNull(transaction.getTransactionId());
        assertNull(transaction.getBalanceBefore());
        assertNull(transaction.getBalanceAfter());
    }

    // ==================== Transaction Type Tests ====================

    @Test
    @DisplayName("Should support all transaction types")
    void shouldSupportAllTransactionTypes() {
        // Test each transaction type
        for (TransactionType type : TransactionType.values()) {
            Transaction transaction = Transaction.builder()
                    .accountNumber("ACC-123456")
                    .transactionType(type)
                    .amount(new BigDecimal("100.00"))
                    .currency("TRY")
                    .status(TransactionStatus.COMPLETED)
                    .build();

            assertEquals(type, transaction.getTransactionType());
        }
    }

    @Test
    @DisplayName("Should handle CREDIT transaction type")
    void shouldHandleCreditTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .build();

        // Assert
        assertEquals(TransactionType.CREDIT, transaction.getTransactionType());
    }

    @Test
    @DisplayName("Should handle DEBIT transaction type")
    void shouldHandleDebitTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.DEBIT)
                .amount(new BigDecimal("500.00"))
                .build();

        // Assert
        assertEquals(TransactionType.DEBIT, transaction.getTransactionType());
    }

    @Test
    @DisplayName("Should handle TRANSFER_DEBIT transaction type")
    void shouldHandleTransferDebitTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.TRANSFER_DEBIT)
                .sourceAccount("ACC-001")
                .destinationAccount("ACC-002")
                .amount(new BigDecimal("500.00"))
                .build();

        // Assert
        assertEquals(TransactionType.TRANSFER_DEBIT, transaction.getTransactionType());
        assertEquals("ACC-001", transaction.getSourceAccount());
        assertEquals("ACC-002", transaction.getDestinationAccount());
    }

    @Test
    @DisplayName("Should handle TRANSFER_CREDIT transaction type")
    void shouldHandleTransferCreditTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.TRANSFER_CREDIT)
                .sourceAccount("ACC-001")
                .destinationAccount("ACC-002")
                .amount(new BigDecimal("500.00"))
                .build();

        // Assert
        assertEquals(TransactionType.TRANSFER_CREDIT, transaction.getTransactionType());
    }

    @Test
    @DisplayName("Should handle OPENING_BALANCE transaction type")
    void shouldHandleOpeningBalanceTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.OPENING_BALANCE)
                .amount(new BigDecimal("10000.00"))
                .balanceBefore(BigDecimal.ZERO)
                .balanceAfter(new BigDecimal("10000.00"))
                .build();

        // Assert
        assertEquals(TransactionType.OPENING_BALANCE, transaction.getTransactionType());
        assertEquals(0, BigDecimal.ZERO.compareTo(transaction.getBalanceBefore()));
    }

    @Test
    @DisplayName("Should handle ADJUSTMENT transaction type")
    void shouldHandleAdjustmentTransactionType() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .transactionType(TransactionType.ADJUSTMENT)
                .amount(new BigDecimal("50.00"))
                .build();

        // Assert
        assertEquals(TransactionType.ADJUSTMENT, transaction.getTransactionType());
    }

    // ==================== Transaction Status Tests ====================

    @Test
    @DisplayName("Should support all transaction statuses")
    void shouldSupportAllTransactionStatuses() {
        // Test each transaction status
        for (TransactionStatus status : TransactionStatus.values()) {
            Transaction transaction = Transaction.builder()
                    .accountNumber("ACC-123456")
                    .transactionType(TransactionType.CREDIT)
                    .amount(new BigDecimal("100.00"))
                    .currency("TRY")
                    .status(status)
                    .build();

            assertEquals(status, transaction.getStatus());
        }
    }

    @Test
    @DisplayName("Should handle COMPLETED status")
    void shouldHandleCompletedStatus() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .status(TransactionStatus.COMPLETED)
                .build();

        // Assert
        assertEquals(TransactionStatus.COMPLETED, transaction.getStatus());
    }

    @Test
    @DisplayName("Should handle PENDING status")
    void shouldHandlePendingStatus() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .status(TransactionStatus.PENDING)
                .build();

        // Assert
        assertEquals(TransactionStatus.PENDING, transaction.getStatus());
    }

    @Test
    @DisplayName("Should handle FAILED status")
    void shouldHandleFailedStatus() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .status(TransactionStatus.FAILED)
                .build();

        // Assert
        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
    }

    @Test
    @DisplayName("Should handle REVERSED status")
    void shouldHandleReversedStatus() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .status(TransactionStatus.REVERSED)
                .build();

        // Assert
        assertEquals(TransactionStatus.REVERSED, transaction.getStatus());
    }

    // ==================== BigDecimal Field Tests ====================

    @Test
    @DisplayName("Should handle BigDecimal amounts with precision")
    void shouldHandleBigDecimalAmountsWithPrecision() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .amount(new BigDecimal("123.45"))
                .balanceBefore(new BigDecimal("1000.00"))
                .balanceAfter(new BigDecimal("1123.45"))
                .build();

        // Assert
        assertEquals(0, new BigDecimal("123.45").compareTo(transaction.getAmount()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(transaction.getBalanceBefore()));
        assertEquals(0, new BigDecimal("1123.45").compareTo(transaction.getBalanceAfter()));
    }

    @Test
    @DisplayName("Should handle large BigDecimal amounts")
    void shouldHandleLargeBigDecimalAmounts() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .amount(new BigDecimal("999999999.99"))
                .balanceBefore(new BigDecimal("1000000000.00"))
                .balanceAfter(new BigDecimal("1999999999.99"))
                .build();

        // Assert
        assertEquals(0, new BigDecimal("999999999.99").compareTo(transaction.getAmount()));
        assertEquals(0, new BigDecimal("1999999999.99").compareTo(transaction.getBalanceAfter()));
    }

    @Test
    @DisplayName("Should handle zero amount")
    void shouldHandleZeroAmount() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .amount(BigDecimal.ZERO)
                .build();

        // Assert
        assertEquals(0, BigDecimal.ZERO.compareTo(transaction.getAmount()));
    }

    // ==================== PrePersist Tests ====================

    @Test
    @DisplayName("Should generate transaction ID on prePersist when null")
    void shouldGenerateTransactionIdOnPrePersistWhenNull() {
        // Arrange
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .build();

        // Act
        transaction.prePersist();

        // Assert
        assertNotNull(transaction.getTransactionId());
        assertTrue(transaction.getTransactionId().startsWith("TXN-"));
    }

    @Test
    @DisplayName("Should not override existing transaction ID on prePersist")
    void shouldNotOverrideExistingTransactionIdOnPrePersist() {
        // Arrange
        String existingId = "TXN-EXISTING-123";
        Transaction transaction = Transaction.builder()
                .transactionId(existingId)
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .build();

        // Act
        transaction.prePersist();

        // Assert
        assertEquals(existingId, transaction.getTransactionId());
    }

    @Test
    @DisplayName("Should set default status to COMPLETED on prePersist when null")
    void shouldSetDefaultStatusToCompletedOnPrePersistWhenNull() {
        // Arrange
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .build();

        // Act
        transaction.prePersist();

        // Assert
        assertEquals(TransactionStatus.COMPLETED, transaction.getStatus());
    }

    @Test
    @DisplayName("Should not override existing status on prePersist")
    void shouldNotOverrideExistingStatusOnPrePersist() {
        // Arrange
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .status(TransactionStatus.PENDING)
                .build();

        // Act
        transaction.prePersist();

        // Assert
        assertEquals(TransactionStatus.PENDING, transaction.getStatus());
    }

    // ==================== Currency Tests ====================

    @Test
    @DisplayName("Should handle TRY currency")
    void shouldHandleTryCurrency() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .currency("TRY")
                .build();

        // Assert
        assertEquals("TRY", transaction.getCurrency());
    }

    @Test
    @DisplayName("Should handle USD currency")
    void shouldHandleUsdCurrency() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .currency("USD")
                .build();

        // Assert
        assertEquals("USD", transaction.getCurrency());
    }

    @Test
    @DisplayName("Should handle EUR currency")
    void shouldHandleEurCurrency() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .currency("EUR")
                .build();

        // Assert
        assertEquals("EUR", transaction.getCurrency());
    }

    @Test
    @DisplayName("Should handle GBP currency")
    void shouldHandleGbpCurrency() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .currency("GBP")
                .build();

        // Assert
        assertEquals("GBP", transaction.getCurrency());
    }

    // ==================== Reference and Metadata Tests ====================

    @Test
    @DisplayName("Should handle reference field")
    void shouldHandleReferenceField() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .reference("TRF-123456")
                .build();

        // Assert
        assertEquals("TRF-123456", transaction.getReference());
    }

    @Test
    @DisplayName("Should handle metadata as JSON string")
    void shouldHandleMetadataAsJsonString() {
        // Arrange
        String jsonMetadata = "{\"transferType\":\"international\",\"fee\":10.50}";

        // Act
        Transaction transaction = Transaction.builder()
                .metadata(jsonMetadata)
                .build();

        // Assert
        assertEquals(jsonMetadata, transaction.getMetadata());
    }

    @Test
    @DisplayName("Should handle null metadata")
    void shouldHandleNullMetadata() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .build();

        // Assert
        assertNull(transaction.getMetadata());
    }

    // ==================== Date Field Tests ====================

    @Test
    @DisplayName("Should handle transaction date")
    void shouldHandleTransactionDate() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();

        // Act
        Transaction transaction = Transaction.builder()
                .transactionDate(now)
                .build();

        // Assert
        assertEquals(now, transaction.getTransactionDate());
    }

    @Test
    @DisplayName("Should allow null transaction date before persistence")
    void shouldAllowNullTransactionDateBeforePersistence() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .build();

        // Assert
        assertNull(transaction.getTransactionDate());
    }

    // ==================== Edge Cases Tests ====================

    @Test
    @DisplayName("Should handle empty description")
    void shouldHandleEmptyDescription() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .description("")
                .build();

        // Assert
        assertEquals("", transaction.getDescription());
    }

    @Test
    @DisplayName("Should handle long description")
    void shouldHandleLongDescription() {
        // Arrange
        String longDescription = "A".repeat(500);

        // Act
        Transaction transaction = Transaction.builder()
                .description(longDescription)
                .build();

        // Assert
        assertEquals(500, transaction.getDescription().length());
    }

    @Test
    @DisplayName("Should handle null optional fields")
    void shouldHandleNullOptionalFields() {
        // Arrange & Act
        Transaction transaction = Transaction.builder()
                .accountNumber("ACC-123456")
                .transactionType(TransactionType.CREDIT)
                .amount(new BigDecimal("1000.00"))
                .currency("TRY")
                .status(TransactionStatus.COMPLETED)
                .build();

        // Assert
        assertNull(transaction.getBalanceBefore());
        assertNull(transaction.getBalanceAfter());
        assertNull(transaction.getReference());
        assertNull(transaction.getDescription());
        assertNull(transaction.getSourceAccount());
        assertNull(transaction.getDestinationAccount());
        assertNull(transaction.getMetadata());
    }
}
