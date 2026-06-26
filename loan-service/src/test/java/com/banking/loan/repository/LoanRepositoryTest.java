package com.banking.loan.repository;

import com.banking.loan.model.Loan;
import com.banking.loan.model.LoanStatus;
import com.banking.loan.model.LoanType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Loan Repository Database Tests")
class LoanRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("loan_test_db")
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
    private LoanRepository loanRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Loan sampleLoan1;
    private Loan sampleLoan2;

    @BeforeEach
    void setUp() {
        loanRepository.deleteAll();

        sampleLoan1 = Loan.builder()
                .loanId("LON-ABC123456789")
                .customerId("CUS-123456")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.PERSONAL)
                .amount(new BigDecimal("50000.00"))
                .interestRate(new BigDecimal("8.50"))
                .termMonths(36)
                .monthlyPayment(new BigDecimal("1577.03"))
                .totalInterest(new BigDecimal("6773.08"))
                .totalAmount(new BigDecimal("56773.08"))
                .creditScore(720)
                .riskLevel("MEDIUM")
                .status(LoanStatus.PENDING)
                .paymentsMade(0)
                .amountPaid(BigDecimal.ZERO)
                .createdAt(LocalDateTime.now())
                .build();

        sampleLoan2 = Loan.builder()
                .loanId("LON-DEF987654321")
                .customerId("CUS-123456")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.AUTO)
                .amount(new BigDecimal("30000.00"))
                .interestRate(new BigDecimal("7.00"))
                .termMonths(60)
                .monthlyPayment(new BigDecimal("594.05"))
                .totalInterest(new BigDecimal("5643.00"))
                .totalAmount(new BigDecimal("35643.00"))
                .creditScore(780)
                .riskLevel("LOW")
                .status(LoanStatus.ACTIVE)
                .paymentsMade(5)
                .amountPaid(new BigDecimal("2970.25"))
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==================== SAVE AND FIND BY ID TESTS ====================

    @Test
    @DisplayName("Should save loan successfully")
    void should_SaveLoan_When_ValidLoanProvided() {
        // When
        Loan savedLoan = loanRepository.save(sampleLoan1);

        // Then
        assertThat(savedLoan).isNotNull();
        assertThat(savedLoan.getId()).isNotNull();
        assertThat(savedLoan.getLoanId()).isEqualTo("LON-ABC123456789");
        assertThat(savedLoan.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(savedLoan.getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Should find loan by database ID")
    void should_FindLoan_When_SearchingByDatabaseId() {
        // Given
        Loan savedLoan = loanRepository.save(sampleLoan1);
        entityManager.flush();
        entityManager.clear();

        // When
        Optional<Loan> found = loanRepository.findById(savedLoan.getId());

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getLoanId()).isEqualTo("LON-ABC123456789");
        assertThat(found.get().getCustomerId()).isEqualTo("CUS-123456");
    }

    @Test
    @DisplayName("Should return empty when loan not found by database ID")
    void should_ReturnEmpty_When_LoanNotFoundByDatabaseId() {
        // When
        Optional<Loan> found = loanRepository.findById(999L);

        // Then
        assertThat(found).isEmpty();
    }

    // ==================== FIND BY LOAN ID TESTS ====================

    @Test
    @DisplayName("Should find loan by loan ID")
    void should_FindLoan_When_SearchingByLoanId() {
        // Given
        loanRepository.save(sampleLoan1);
        entityManager.flush();
        entityManager.clear();

        // When
        Optional<Loan> found = loanRepository.findByLoanId("LON-ABC123456789");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getCustomerId()).isEqualTo("CUS-123456");
        assertThat(found.get().getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Should return empty when loan not found by loan ID")
    void should_ReturnEmpty_When_LoanNotFoundByLoanId() {
        // When
        Optional<Loan> found = loanRepository.findByLoanId("LON-NOTFOUND");

        // Then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find loan by loan ID case-sensitive")
    void should_NotFind_When_LoanIdCaseMismatch() {
        // Given
        loanRepository.save(sampleLoan1);
        entityManager.flush();

        // When
        Optional<Loan> found = loanRepository.findByLoanId("lon-abc123456789"); // lowercase

        // Then
        assertThat(found).isEmpty();
    }

    // ==================== FIND BY CUSTOMER ID TESTS ====================

    @Test
    @DisplayName("Should find all loans by customer ID")
    void should_FindAllLoans_When_SearchingByCustomerId() {
        // Given
        loanRepository.save(sampleLoan1);
        loanRepository.save(sampleLoan2);
        entityManager.flush();
        entityManager.clear();

        // When
        List<Loan> loans = loanRepository.findByCustomerId("CUS-123456");

        // Then
        assertThat(loans).hasSize(2);
        assertThat(loans).extracting(Loan::getLoanId)
                .containsExactlyInAnyOrder("LON-ABC123456789", "LON-DEF987654321");
    }

    @Test
    @DisplayName("Should return empty list when customer has no loans")
    void should_ReturnEmptyList_When_CustomerHasNoLoans() {
        // When
        List<Loan> loans = loanRepository.findByCustomerId("CUS-NOLOANS");

        // Then
        assertThat(loans).isEmpty();
    }

    @Test
    @DisplayName("Should find single loan when customer has only one")
    void should_FindSingleLoan_When_CustomerHasOneLoan() {
        // Given
        Loan loan = Loan.builder()
                .loanId("LON-SINGLE")
                .customerId("CUS-SINGLE")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.EDUCATION)
                .amount(new BigDecimal("20000.00"))
                .interestRate(new BigDecimal("5.00"))
                .termMonths(48)
                .status(LoanStatus.PENDING)
                .paymentsMade(0)
                .amountPaid(BigDecimal.ZERO)
                .build();

        loanRepository.save(loan);
        entityManager.flush();

        // When
        List<Loan> loans = loanRepository.findByCustomerId("CUS-SINGLE");

        // Then
        assertThat(loans).hasSize(1);
        assertThat(loans.get(0).getLoanId()).isEqualTo("LON-SINGLE");
    }

    // ==================== FIND BY STATUS TESTS ====================

    @Test
    @DisplayName("Should find all loans by status")
    void should_FindAllLoans_When_SearchingByStatus() {
        // Given
        loanRepository.save(sampleLoan1); // PENDING
        loanRepository.save(sampleLoan2); // ACTIVE

        Loan loan3 = Loan.builder()
                .loanId("LON-GHI111222333")
                .customerId("CUS-789012")
                .accountNumber("TR330006100519786457841327")
                .loanType(LoanType.BUSINESS)
                .amount(new BigDecimal("100000.00"))
                .interestRate(new BigDecimal("9.50"))
                .termMonths(84)
                .status(LoanStatus.PENDING)
                .paymentsMade(0)
                .amountPaid(BigDecimal.ZERO)
                .build();

        loanRepository.save(loan3);
        entityManager.flush();

        // When
        List<Loan> pendingLoans = loanRepository.findByStatus(LoanStatus.PENDING);
        List<Loan> activeLoans = loanRepository.findByStatus(LoanStatus.ACTIVE);

        // Then
        assertThat(pendingLoans).hasSize(2);
        assertThat(activeLoans).hasSize(1);
        assertThat(pendingLoans).extracting(Loan::getLoanId)
                .containsExactlyInAnyOrder("LON-ABC123456789", "LON-GHI111222333");
        assertThat(activeLoans.get(0).getLoanId()).isEqualTo("LON-DEF987654321");
    }

    @Test
    @DisplayName("Should return empty list when no loans with given status")
    void should_ReturnEmptyList_When_NoLoansWithStatus() {
        // Given
        loanRepository.save(sampleLoan1); // PENDING

        // When
        List<Loan> approvedLoans = loanRepository.findByStatus(LoanStatus.APPROVED);

        // Then
        assertThat(approvedLoans).isEmpty();
    }

    // ==================== FIND BY CUSTOMER ID AND STATUS TESTS ====================

    @Test
    @DisplayName("Should find loans by customer ID and status")
    void should_FindLoans_When_SearchingByCustomerIdAndStatus() {
        // Given
        loanRepository.save(sampleLoan1); // CUS-123456, PENDING
        loanRepository.save(sampleLoan2); // CUS-123456, ACTIVE
        entityManager.flush();

        // When
        List<Loan> pendingLoans = loanRepository.findByCustomerIdAndStatus("CUS-123456", LoanStatus.PENDING);
        List<Loan> activeLoans = loanRepository.findByCustomerIdAndStatus("CUS-123456", LoanStatus.ACTIVE);

        // Then
        assertThat(pendingLoans).hasSize(1);
        assertThat(pendingLoans.get(0).getLoanId()).isEqualTo("LON-ABC123456789");
        assertThat(activeLoans).hasSize(1);
        assertThat(activeLoans.get(0).getLoanId()).isEqualTo("LON-DEF987654321");
    }

    @Test
    @DisplayName("Should return empty list when no matching customer and status")
    void should_ReturnEmptyList_When_NoMatchingCustomerAndStatus() {
        // Given
        loanRepository.save(sampleLoan1); // CUS-123456, PENDING

        // When
        List<Loan> loans = loanRepository.findByCustomerIdAndStatus("CUS-123456", LoanStatus.APPROVED);

        // Then
        assertThat(loans).isEmpty();
    }

    // ==================== FIND BY ACCOUNT NUMBER TESTS ====================

    @Test
    @DisplayName("Should find all loans by account number")
    void should_FindAllLoans_When_SearchingByAccountNumber() {
        // Given
        loanRepository.save(sampleLoan1);
        loanRepository.save(sampleLoan2);
        entityManager.flush();

        // When
        List<Loan> loans = loanRepository.findByAccountNumber("TR330006100519786457841326");

        // Then
        assertThat(loans).hasSize(2);
        assertThat(loans).extracting(Loan::getLoanId)
                .containsExactlyInAnyOrder("LON-ABC123456789", "LON-DEF987654321");
    }

    @Test
    @DisplayName("Should return empty list when no loans for account")
    void should_ReturnEmptyList_When_NoLoansForAccount() {
        // When
        List<Loan> loans = loanRepository.findByAccountNumber("TR330006100519786457841999");

        // Then
        assertThat(loans).isEmpty();
    }

    // ==================== COUNT BY CUSTOMER ID TESTS ====================

    @Test
    @DisplayName("Should count loans by customer ID")
    void should_CountLoans_When_CustomerHasMultipleLoans() {
        // Given
        loanRepository.save(sampleLoan1);
        loanRepository.save(sampleLoan2);
        entityManager.flush();

        // When
        Long count = loanRepository.countByCustomerId("CUS-123456");

        // Then
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should return zero when customer has no loans")
    void should_ReturnZero_When_CustomerHasNoLoans() {
        // When
        Long count = loanRepository.countByCustomerId("CUS-NOLOANS");

        // Then
        assertThat(count).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should return one when customer has single loan")
    void should_ReturnOne_When_CustomerHasSingleLoan() {
        // Given
        Loan loan = Loan.builder()
                .loanId("LON-SINGLE")
                .customerId("CUS-SINGLE")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.PERSONAL)
                .amount(new BigDecimal("10000.00"))
                .interestRate(new BigDecimal("6.00"))
                .termMonths(24)
                .status(LoanStatus.PENDING)
                .paymentsMade(0)
                .amountPaid(BigDecimal.ZERO)
                .build();

        loanRepository.save(loan);
        entityManager.flush();

        // When
        Long count = loanRepository.countByCustomerId("CUS-SINGLE");

        // Then
        assertThat(count).isEqualTo(1L);
    }

    // ==================== UPDATE TESTS ====================

    @Test
    @DisplayName("Should update loan status successfully")
    void should_UpdateStatus_When_LoanStatusChanged() {
        // Given
        Loan savedLoan = loanRepository.save(sampleLoan1);
        entityManager.flush();
        entityManager.clear();

        // When
        savedLoan.setStatus(LoanStatus.APPROVED);
        savedLoan.setApprovedBy("admin123");
        savedLoan.setApprovedAt(LocalDateTime.now());
        Loan updatedLoan = loanRepository.save(savedLoan);
        entityManager.flush();

        // Then
        Optional<Loan> found = loanRepository.findByLoanId("LON-ABC123456789");
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(found.get().getApprovedBy()).isEqualTo("admin123");
        assertThat(found.get().getApprovedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should update loan payment information")
    void should_UpdatePaymentInfo_When_PaymentRecorded() {
        // Given
        Loan savedLoan = loanRepository.save(sampleLoan2);
        entityManager.flush();
        entityManager.clear();

        // When
        savedLoan.setPaymentsMade(6);
        savedLoan.setAmountPaid(new BigDecimal("3564.30"));
        loanRepository.save(savedLoan);
        entityManager.flush();

        // Then
        Optional<Loan> found = loanRepository.findByLoanId("LON-DEF987654321");
        assertThat(found).isPresent();
        assertThat(found.get().getPaymentsMade()).isEqualTo(6);
        assertThat(found.get().getAmountPaid()).isEqualByComparingTo(new BigDecimal("3564.30"));
    }

    // ==================== DELETE TESTS ====================

    @Test
    @DisplayName("Should delete loan successfully")
    void should_DeleteLoan_When_LoanExists() {
        // Given
        Loan savedLoan = loanRepository.save(sampleLoan1);
        entityManager.flush();

        // When
        loanRepository.delete(savedLoan);
        entityManager.flush();

        // Then
        Optional<Loan> found = loanRepository.findByLoanId("LON-ABC123456789");
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should delete loan by ID successfully")
    void should_DeleteLoan_When_DeletingById() {
        // Given
        Loan savedLoan = loanRepository.save(sampleLoan1);
        entityManager.flush();

        // When
        loanRepository.deleteById(savedLoan.getId());
        entityManager.flush();

        // Then
        Optional<Loan> found = loanRepository.findById(savedLoan.getId());
        assertThat(found).isEmpty();
    }

    // ==================== BIGDECIMAL PRECISION TESTS ====================

    @Test
    @DisplayName("Should preserve BigDecimal precision")
    void should_PreservePrecision_When_SavingBigDecimalValues() {
        // Given
        Loan loan = Loan.builder()
                .loanId("LON-PRECISION")
                .customerId("CUS-PRECISION")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.PERSONAL)
                .amount(new BigDecimal("12345.67"))
                .interestRate(new BigDecimal("8.99"))
                .termMonths(24)
                .monthlyPayment(new BigDecimal("564.89"))
                .totalInterest(new BigDecimal("1212.36"))
                .totalAmount(new BigDecimal("13558.03"))
                .status(LoanStatus.PENDING)
                .paymentsMade(0)
                .amountPaid(new BigDecimal("0.00"))
                .build();

        loanRepository.save(loan);
        entityManager.flush();
        entityManager.clear();

        // When
        Optional<Loan> found = loanRepository.findByLoanId("LON-PRECISION");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
        assertThat(found.get().getInterestRate()).isEqualByComparingTo(new BigDecimal("8.99"));
        assertThat(found.get().getMonthlyPayment()).isEqualByComparingTo(new BigDecimal("564.89"));
    }
}
