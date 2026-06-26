package com.banking.transaction.repository;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("TransactionRepository Database Tests")
class TransactionRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("transaction_test_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TransactionRepository transactionRepository;

    private String testAccountNumber;
    private LocalDateTime baseDate;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        testAccountNumber = "1234567890";
        baseDate = LocalDateTime.now();
    }

    // ==================== findByTransactionId() Tests ====================

    @Test
    @DisplayName("Should find transaction by transaction ID")
    void shouldFindTransactionByTransactionId() {
        // Arrange
        Transaction transaction = createTestTransaction(
                testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        Transaction saved = transactionRepository.save(transaction);

        // Act
        Optional<Transaction> result = transactionRepository.findByTransactionId(saved.getTransactionId());

        // Assert
        assertTrue(result.isPresent());
        assertEquals(saved.getTransactionId(), result.get().getTransactionId());
        assertEquals(testAccountNumber, result.get().getAccountNumber());
    }

    @Test
    @DisplayName("Should return empty when transaction ID not found")
    void shouldReturnEmptyWhenTransactionIdNotFound() {
        // Act
        Optional<Transaction> result = transactionRepository.findByTransactionId("NON-EXISTENT");

        // Assert
        assertFalse(result.isPresent());
    }

    @Test
    @DisplayName("Should handle unique transaction ID constraint")
    void shouldHandleUniqueTransactionIdConstraint() {
        // Arrange
        Transaction transaction1 = createTestTransaction(
                testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        transaction1.setTransactionId("TXN-UNIQUE-123");
        transactionRepository.save(transaction1);

        Transaction transaction2 = createTestTransaction(
                testAccountNumber, TransactionType.DEBIT, new BigDecimal("500.00"));
        transaction2.setTransactionId("TXN-UNIQUE-123");

        // Act & Assert
        assertThrows(Exception.class, () -> {
            transactionRepository.save(transaction2);
            transactionRepository.flush();
        });
    }

    // ==================== findByAccountNumberOrderByTransactionDateDesc() Tests ====================

    @Test
    @DisplayName("Should find transactions by account number with pagination")
    void shouldFindTransactionsByAccountNumberWithPagination() {
        // Arrange
        createAndSaveMultipleTransactions(testAccountNumber, 5);
        Pageable pageable = PageRequest.of(0, 3, Sort.by("transactionDate").descending());

        // Act
        Page<Transaction> result = transactionRepository
                .findByAccountNumberOrderByTransactionDateDesc(testAccountNumber, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(3, result.getContent().size());
        assertEquals(5, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
    }

    @Test
    @DisplayName("Should return transactions ordered by date descending")
    void shouldReturnTransactionsOrderedByDateDescending() throws InterruptedException {
        // Arrange
        Transaction t1 = createTestTransaction(testAccountNumber, TransactionType.CREDIT, new BigDecimal("100.00"));
        Transaction t2 = createTestTransaction(testAccountNumber, TransactionType.DEBIT, new BigDecimal("50.00"));
        Transaction t3 = createTestTransaction(testAccountNumber, TransactionType.CREDIT, new BigDecimal("200.00"));

        transactionRepository.save(t1);
        Thread.sleep(10);
        transactionRepository.save(t2);
        Thread.sleep(10);
        transactionRepository.save(t3);

        Pageable pageable = PageRequest.of(0, 10);

        // Act
        Page<Transaction> result = transactionRepository
                .findByAccountNumberOrderByTransactionDateDesc(testAccountNumber, pageable);

        // Assert
        assertEquals(3, result.getContent().size());
        // Most recent transaction should be first
        assertTrue(result.getContent().get(0).getTransactionDate()
                .isAfter(result.getContent().get(1).getTransactionDate()) ||
                result.getContent().get(0).getTransactionDate()
                        .isEqual(result.getContent().get(1).getTransactionDate()));
    }

    @Test
    @DisplayName("Should return empty page when no transactions for account")
    void shouldReturnEmptyPageWhenNoTransactionsForAccount() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);

        // Act
        Page<Transaction> result = transactionRepository
                .findByAccountNumberOrderByTransactionDateDesc("UNKNOWN-ACCOUNT", pageable);

        // Assert
        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getTotalElements());
    }

    // ==================== findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc() Tests ====================

    @Test
    @DisplayName("Should find transactions by account and date range")
    void shouldFindTransactionsByAccountAndDateRange() {
        // Arrange
        LocalDateTime startDate = baseDate.minusDays(7);
        LocalDateTime endDate = baseDate;

        createAndSaveTransactionWithDate(testAccountNumber, baseDate.minusDays(10)); // Outside range
        createAndSaveTransactionWithDate(testAccountNumber, baseDate.minusDays(5));  // Inside range
        createAndSaveTransactionWithDate(testAccountNumber, baseDate.minusDays(2));  // Inside range
        createAndSaveTransactionWithDate(testAccountNumber, baseDate.plusDays(1));   // Outside range

        // Act
        List<Transaction> result = transactionRepository
                .findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc(
                        testAccountNumber, startDate, endDate);

        // Assert
        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("Should return empty list when no transactions in date range")
    void shouldReturnEmptyListWhenNoTransactionsInDateRange() {
        // Arrange
        LocalDateTime startDate = baseDate.minusDays(30);
        LocalDateTime endDate = baseDate.minusDays(20);

        createAndSaveTransactionWithDate(testAccountNumber, baseDate);

        // Act
        List<Transaction> result = transactionRepository
                .findByAccountNumberAndTransactionDateBetweenOrderByTransactionDateDesc(
                        testAccountNumber, startDate, endDate);

        // Assert
        assertTrue(result.isEmpty());
    }

    // ==================== findByAccountAndDateRangeAndType() Tests ====================

    @Test
    @DisplayName("Should find transactions by account, date range, and type")
    void shouldFindTransactionsByAccountDateRangeAndType() {
        // Arrange
        LocalDateTime startDate = baseDate.minusDays(7);
        LocalDateTime endDate = baseDate;
        Pageable pageable = PageRequest.of(0, 10);

        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(5), TransactionType.CREDIT);
        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(3), TransactionType.DEBIT);
        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(2), TransactionType.CREDIT);

        // Act
        Page<Transaction> result = transactionRepository.findByAccountAndDateRangeAndType(
                testAccountNumber, startDate, endDate, TransactionType.CREDIT, pageable);

        // Assert
        assertEquals(2, result.getTotalElements());
        assertTrue(result.getContent().stream()
                .allMatch(t -> t.getTransactionType() == TransactionType.CREDIT));
    }

    @Test
    @DisplayName("Should find all transactions when type is null")
    void shouldFindAllTransactionsWhenTypeIsNull() {
        // Arrange
        LocalDateTime startDate = baseDate.minusDays(7);
        LocalDateTime endDate = baseDate;
        Pageable pageable = PageRequest.of(0, 10);

        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(5), TransactionType.CREDIT);
        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(3), TransactionType.DEBIT);
        createAndSaveTransactionWithDateAndType(testAccountNumber, baseDate.minusDays(2), TransactionType.TRANSFER_CREDIT);

        // Act
        Page<Transaction> result = transactionRepository.findByAccountAndDateRangeAndType(
                testAccountNumber, startDate, endDate, null, pageable);

        // Assert
        assertEquals(3, result.getTotalElements());
    }

    @Test
    @DisplayName("Should handle pagination in complex query")
    void shouldHandlePaginationInComplexQuery() {
        // Arrange
        LocalDateTime startDate = baseDate.minusDays(7);
        LocalDateTime endDate = baseDate;
        Pageable pageable = PageRequest.of(0, 2, Sort.by("transactionDate").descending());

        for (int i = 0; i < 5; i++) {
            createAndSaveTransactionWithDateAndType(
                    testAccountNumber, baseDate.minusDays(i), TransactionType.CREDIT);
        }

        // Act
        Page<Transaction> result = transactionRepository.findByAccountAndDateRangeAndType(
                testAccountNumber, startDate, endDate, TransactionType.CREDIT, pageable);

        // Assert
        assertEquals(2, result.getContent().size());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
    }

    // ==================== findByReference() Tests ====================

    @Test
    @DisplayName("Should find transactions by reference")
    void shouldFindTransactionsByReference() {
        // Arrange
        String reference = "TRF-123456";
        Transaction t1 = createTestTransaction(testAccountNumber, TransactionType.TRANSFER_DEBIT, new BigDecimal("500.00"));
        t1.setReference(reference);
        Transaction t2 = createTestTransaction("ACC-002", TransactionType.TRANSFER_CREDIT, new BigDecimal("500.00"));
        t2.setReference(reference);

        transactionRepository.save(t1);
        transactionRepository.save(t2);

        // Act
        List<Transaction> result = transactionRepository.findByReference(reference);

        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(t -> reference.equals(t.getReference())));
    }

    @Test
    @DisplayName("Should return empty list when no transactions with reference")
    void shouldReturnEmptyListWhenNoTransactionsWithReference() {
        // Act
        List<Transaction> result = transactionRepository.findByReference("UNKNOWN-REF");

        // Assert
        assertTrue(result.isEmpty());
    }

    // ==================== countByAccountNumber() Tests ====================

    @Test
    @DisplayName("Should count transactions by account number")
    void shouldCountTransactionsByAccountNumber() {
        // Arrange
        createAndSaveMultipleTransactions(testAccountNumber, 7);
        createAndSaveMultipleTransactions("OTHER-ACCOUNT", 3);

        // Act
        long count = transactionRepository.countByAccountNumber(testAccountNumber);

        // Assert
        assertEquals(7, count);
    }

    @Test
    @DisplayName("Should return zero when no transactions for account")
    void shouldReturnZeroWhenNoTransactionsForAccount() {
        // Act
        long count = transactionRepository.countByAccountNumber("UNKNOWN-ACCOUNT");

        // Assert
        assertEquals(0, count);
    }

    // ==================== sumAmountByAccountAndType() Tests ====================

    @Test
    @DisplayName("Should sum amounts by account and transaction type")
    void shouldSumAmountsByAccountAndType() {
        // Arrange
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.CREDIT, new BigDecimal("500.00"));
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.DEBIT, new BigDecimal("300.00"));

        // Act
        BigDecimal creditSum = transactionRepository.sumAmountByAccountAndType(
                testAccountNumber, TransactionType.CREDIT);
        BigDecimal debitSum = transactionRepository.sumAmountByAccountAndType(
                testAccountNumber, TransactionType.DEBIT);

        // Assert
        assertEquals(0, new BigDecimal("1500.00").compareTo(creditSum));
        assertEquals(0, new BigDecimal("300.00").compareTo(debitSum));
    }

    @Test
    @DisplayName("Should return zero when no transactions of type")
    void shouldReturnZeroWhenNoTransactionsOfType() {
        // Arrange
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));

        // Act
        BigDecimal debitSum = transactionRepository.sumAmountByAccountAndType(
                testAccountNumber, TransactionType.DEBIT);

        // Assert
        assertEquals(0, BigDecimal.ZERO.compareTo(debitSum));
    }

    @Test
    @DisplayName("Should only sum completed transactions")
    void shouldOnlySumCompletedTransactions() {
        // Arrange
        Transaction completed = createTestTransaction(testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        completed.setStatus(TransactionStatus.COMPLETED);
        transactionRepository.save(completed);

        Transaction pending = createTestTransaction(testAccountNumber, TransactionType.CREDIT, new BigDecimal("500.00"));
        pending.setStatus(TransactionStatus.PENDING);
        transactionRepository.save(pending);

        // Act
        BigDecimal creditSum = transactionRepository.sumAmountByAccountAndType(
                testAccountNumber, TransactionType.CREDIT);

        // Assert
        // Should only include completed transaction
        assertEquals(0, new BigDecimal("1000.00").compareTo(creditSum));
    }

    @Test
    @DisplayName("Should handle BigDecimal precision correctly")
    void shouldHandleBigDecimalPrecisionCorrectly() {
        // Arrange
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.CREDIT, new BigDecimal("123.45"));
        createAndSaveTransactionWithType(testAccountNumber, TransactionType.CREDIT, new BigDecimal("678.90"));

        // Act
        BigDecimal sum = transactionRepository.sumAmountByAccountAndType(
                testAccountNumber, TransactionType.CREDIT);

        // Assert
        assertEquals(0, new BigDecimal("802.35").compareTo(sum));
    }

    // ==================== Save and Update Tests ====================

    @Test
    @DisplayName("Should save transaction successfully")
    void shouldSaveTransactionSuccessfully() {
        // Arrange
        Transaction transaction = createTestTransaction(
                testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));

        // Act
        Transaction saved = transactionRepository.save(transaction);

        // Assert
        assertNotNull(saved.getId());
        assertNotNull(saved.getTransactionId());
        assertEquals(testAccountNumber, saved.getAccountNumber());
        assertEquals(TransactionType.CREDIT, saved.getTransactionType());
    }

    @Test
    @DisplayName("Should generate transaction ID on save")
    void shouldGenerateTransactionIdOnSave() {
        // Arrange
        Transaction transaction = createTestTransaction(
                testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        transaction.setTransactionId(null);

        // Act
        Transaction saved = transactionRepository.save(transaction);

        // Assert
        assertNotNull(saved.getTransactionId());
        assertTrue(saved.getTransactionId().startsWith("TXN-"));
    }

    @Test
    @DisplayName("Should set default status on save")
    void shouldSetDefaultStatusOnSave() {
        // Arrange
        Transaction transaction = createTestTransaction(
                testAccountNumber, TransactionType.CREDIT, new BigDecimal("1000.00"));
        transaction.setStatus(null);

        // Act
        Transaction saved = transactionRepository.save(transaction);

        // Assert
        assertEquals(TransactionStatus.COMPLETED, saved.getStatus());
    }

    @Test
    @DisplayName("Should preserve all transaction fields on save")
    void shouldPreserveAllTransactionFieldsOnSave() {
        // Arrange
        Transaction transaction = Transaction.builder()
                .accountNumber(testAccountNumber)
                .transactionType(TransactionType.TRANSFER_DEBIT)
                .amount(new BigDecimal("500.00"))
                .currency("USD")
                .balanceBefore(new BigDecimal("2000.00"))
                .balanceAfter(new BigDecimal("1500.00"))
                .reference("REF-123")
                .description("Transfer payment")
                .status(TransactionStatus.COMPLETED)
                .sourceAccount("ACC-001")
                .destinationAccount("ACC-002")
                .metadata("{\"key\":\"value\"}")
                .build();

        // Act
        Transaction saved = transactionRepository.save(transaction);

        // Assert
        assertEquals(testAccountNumber, saved.getAccountNumber());
        assertEquals(TransactionType.TRANSFER_DEBIT, saved.getTransactionType());
        assertEquals(0, new BigDecimal("500.00").compareTo(saved.getAmount()));
        assertEquals("USD", saved.getCurrency());
        assertEquals(0, new BigDecimal("2000.00").compareTo(saved.getBalanceBefore()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(saved.getBalanceAfter()));
        assertEquals("REF-123", saved.getReference());
        assertEquals("Transfer payment", saved.getDescription());
        assertEquals(TransactionStatus.COMPLETED, saved.getStatus());
        assertEquals("ACC-001", saved.getSourceAccount());
        assertEquals("ACC-002", saved.getDestinationAccount());
        assertEquals("{\"key\":\"value\"}", saved.getMetadata());
    }

    // ==================== Helper Methods ====================

    private Transaction createTestTransaction(String accountNumber, TransactionType type, BigDecimal amount) {
        return Transaction.builder()
                .accountNumber(accountNumber)
                .transactionType(type)
                .amount(amount)
                .currency("TRY")
                .balanceBefore(new BigDecimal("5000.00"))
                .balanceAfter(new BigDecimal("6000.00"))
                .description("Test transaction")
                .status(TransactionStatus.COMPLETED)
                .build();
    }

    private void createAndSaveMultipleTransactions(String accountNumber, int count) {
        for (int i = 0; i < count; i++) {
            Transaction transaction = createTestTransaction(
                    accountNumber, TransactionType.CREDIT, new BigDecimal("100.00"));
            transactionRepository.save(transaction);
            try {
                Thread.sleep(10); // Ensure different timestamps
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void createAndSaveTransactionWithDate(String accountNumber, LocalDateTime date) {
        Transaction transaction = createTestTransaction(
                accountNumber, TransactionType.CREDIT, new BigDecimal("100.00"));
        transactionRepository.save(transaction);
    }

    private void createAndSaveTransactionWithDateAndType(
            String accountNumber, LocalDateTime date, TransactionType type) {
        Transaction transaction = createTestTransaction(accountNumber, type, new BigDecimal("100.00"));
        transactionRepository.save(transaction);
    }

    private void createAndSaveTransactionWithType(
            String accountNumber, TransactionType type, BigDecimal amount) {
        Transaction transaction = createTestTransaction(accountNumber, type, amount);
        transactionRepository.save(transaction);
    }
}
