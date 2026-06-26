package com.banking.loan.service;

import com.banking.loan.dto.LoanApplicationRequest;
import com.banking.loan.dto.LoanResponse;
import com.banking.loan.model.Loan;
import com.banking.loan.model.LoanStatus;
import com.banking.loan.model.LoanType;
import com.banking.loan.repository.LoanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Loan Service Tests")
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private LoanService loanService;

    private LoanApplicationRequest loanApplicationRequest;
    private Loan sampleLoan;

    @BeforeEach
    void setUp() {
        loanApplicationRequest = new LoanApplicationRequest();
        loanApplicationRequest.setCustomerId("CUS-123456");
        loanApplicationRequest.setAccountNumber("TR330006100519786457841326");
        loanApplicationRequest.setLoanType(LoanType.PERSONAL);
        loanApplicationRequest.setAmount(new BigDecimal("50000.00"));
        loanApplicationRequest.setInterestRate(new BigDecimal("8.50"));
        loanApplicationRequest.setTermMonths(36);

        sampleLoan = Loan.builder()
                .id(1L)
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
    }

    // ==================== APPLY FOR LOAN TESTS ====================

    @Test
    @DisplayName("Should apply for loan successfully with PERSONAL loan type")
    void should_ApplyForLoanSuccessfully_When_ValidPersonalLoanRequest() {
        // Given
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getLoanId()).startsWith("LON-");
        assertThat(response.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(response.getStatus()).isEqualTo(LoanStatus.PENDING);
        assertThat(response.getCreditScore()).isNotNull();
        assertThat(response.getMonthlyPayment()).isNotNull();

        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    @DisplayName("Should apply for loan successfully with HOME loan type")
    void should_ApplyForLoanSuccessfully_When_ValidHomeLoanRequest() {
        // Given
        loanApplicationRequest.setLoanType(LoanType.HOME);
        loanApplicationRequest.setAmount(new BigDecimal("200000.00"));
        loanApplicationRequest.setTermMonths(240);
        loanApplicationRequest.setInterestRate(new BigDecimal("5.50"));

        Loan homeLoan = Loan.builder()
                .loanId("LON-DEF123456789")
                .loanType(LoanType.HOME)
                .amount(new BigDecimal("200000.00"))
                .status(LoanStatus.PENDING)
                .build();

        when(loanRepository.save(any(Loan.class))).thenReturn(homeLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getLoanType()).isEqualTo(LoanType.HOME);
        assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("200000.00"));

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getLoanType()).isEqualTo(LoanType.HOME);
    }

    @Test
    @DisplayName("Should apply for loan successfully with AUTO loan type")
    void should_ApplyForLoanSuccessfully_When_ValidAutoLoanRequest() {
        // Given
        loanApplicationRequest.setLoanType(LoanType.AUTO);
        loanApplicationRequest.setAmount(new BigDecimal("30000.00"));
        loanApplicationRequest.setTermMonths(60);

        Loan autoLoan = Loan.builder()
                .loanId("LON-GHI123456789")
                .loanType(LoanType.AUTO)
                .status(LoanStatus.PENDING)
                .build();

        when(loanRepository.save(any(Loan.class))).thenReturn(autoLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getLoanType()).isEqualTo(LoanType.AUTO);
        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    @DisplayName("Should apply for loan successfully with BUSINESS loan type")
    void should_ApplyForLoanSuccessfully_When_ValidBusinessLoanRequest() {
        // Given
        loanApplicationRequest.setLoanType(LoanType.BUSINESS);
        loanApplicationRequest.setAmount(new BigDecimal("100000.00"));

        Loan businessLoan = Loan.builder()
                .loanId("LON-JKL123456789")
                .loanType(LoanType.BUSINESS)
                .status(LoanStatus.PENDING)
                .build();

        when(loanRepository.save(any(Loan.class))).thenReturn(businessLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getLoanType()).isEqualTo(LoanType.BUSINESS);
        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    @DisplayName("Should calculate monthly payment correctly")
    void should_CalculateMonthlyPaymentCorrectly_When_ApplyingForLoan() {
        // Given
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response.getMonthlyPayment()).isNotNull();
        assertThat(response.getMonthlyPayment()).isGreaterThan(BigDecimal.ZERO);

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getMonthlyPayment()).isNotNull();
    }

    @Test
    @DisplayName("Should set credit score when applying for loan")
    void should_SetCreditScore_When_ApplyingForLoan() {
        // Given
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        assertThat(response.getCreditScore()).isNotNull();
        assertThat(response.getCreditScore()).isBetween(650, 850);

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getCreditScore()).isBetween(650, 850);
        assertThat(loanCaptor.getValue().getRiskLevel()).isIn("LOW", "MEDIUM", "HIGH");
    }

    @Test
    @DisplayName("Should generate unique loan ID with correct format")
    void should_GenerateUniqueLoanId_When_ApplyingForLoan() {
        // Given
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.applyForLoan(loanApplicationRequest);

        // Then
        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());

        String loanId = loanCaptor.getValue().getLoanId();
        assertThat(loanId).startsWith("LON-");
        assertThat(loanId).hasSize(16); // LON- + 12 characters
        assertThat(loanId).matches("LON-[A-Z0-9]{12}");
    }

    // ==================== GET LOAN TESTS ====================

    @Test
    @DisplayName("Should get loan successfully by loan ID")
    void should_GetLoanSuccessfully_When_LoanExists() {
        // Given
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));

        // When
        LoanResponse response = loanService.getLoan("LON-ABC123456789");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getLoanId()).isEqualTo("LON-ABC123456789");
        assertThat(response.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));

        verify(loanRepository).findByLoanId("LON-ABC123456789");
    }

    @Test
    @DisplayName("Should throw exception when loan not found")
    void should_ThrowException_When_LoanNotFound() {
        // Given
        when(loanRepository.findByLoanId("LON-NOTFOUND")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> loanService.getLoan("LON-NOTFOUND"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Loan not found");

        verify(loanRepository).findByLoanId("LON-NOTFOUND");
    }

    // ==================== GET CUSTOMER LOANS TESTS ====================

    @Test
    @DisplayName("Should get all customer loans successfully")
    void should_GetAllCustomerLoans_When_CustomerHasMultipleLoans() {
        // Given
        Loan loan1 = Loan.builder()
                .loanId("LON-111111111111")
                .customerId("CUS-123456")
                .amount(new BigDecimal("30000.00"))
                .status(LoanStatus.ACTIVE)
                .build();

        Loan loan2 = Loan.builder()
                .loanId("LON-222222222222")
                .customerId("CUS-123456")
                .amount(new BigDecimal("50000.00"))
                .status(LoanStatus.PENDING)
                .build();

        when(loanRepository.findByCustomerId("CUS-123456")).thenReturn(Arrays.asList(loan1, loan2));

        // When
        List<LoanResponse> responses = loanService.getCustomerLoans("CUS-123456");

        // Then
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getLoanId()).isEqualTo("LON-111111111111");
        assertThat(responses.get(1).getLoanId()).isEqualTo("LON-222222222222");

        verify(loanRepository).findByCustomerId("CUS-123456");
    }

    @Test
    @DisplayName("Should return empty list when customer has no loans")
    void should_ReturnEmptyList_When_CustomerHasNoLoans() {
        // Given
        when(loanRepository.findByCustomerId("CUS-NOLOANS")).thenReturn(Collections.emptyList());

        // When
        List<LoanResponse> responses = loanService.getCustomerLoans("CUS-NOLOANS");

        // Then
        assertThat(responses).isEmpty();
        verify(loanRepository).findByCustomerId("CUS-NOLOANS");
    }

    @Test
    @DisplayName("Should get single loan when customer has only one")
    void should_GetSingleLoan_When_CustomerHasOneLoan() {
        // Given
        when(loanRepository.findByCustomerId("CUS-123456")).thenReturn(Collections.singletonList(sampleLoan));

        // When
        List<LoanResponse> responses = loanService.getCustomerLoans("CUS-123456");

        // Then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getLoanId()).isEqualTo("LON-ABC123456789");
        verify(loanRepository).findByCustomerId("CUS-123456");
    }

    // ==================== APPROVE LOAN TESTS ====================

    @Test
    @DisplayName("Should approve loan successfully")
    void should_ApproveLoanSuccessfully_When_LoanExists() {
        // Given
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.approveLoan("LON-ABC123456789", "manager123");

        // Then
        assertThat(response).isNotNull();

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(loanCaptor.getValue().getApprovedBy()).isEqualTo("manager123");
        assertThat(loanCaptor.getValue().getApprovedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw exception when approving non-existent loan")
    void should_ThrowException_When_ApprovingNonExistentLoan() {
        // Given
        when(loanRepository.findByLoanId("LON-NOTFOUND")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> loanService.approveLoan("LON-NOTFOUND", "manager123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Loan not found");

        verify(loanRepository).findByLoanId("LON-NOTFOUND");
        verify(loanRepository, never()).save(any());
    }

    // ==================== REJECT LOAN TESTS ====================

    @Test
    @DisplayName("Should reject loan successfully with reason")
    void should_RejectLoanSuccessfully_When_LoanExists() {
        // Given
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.rejectLoan("LON-ABC123456789", "reviewer123", "Insufficient income");

        // Then
        assertThat(response).isNotNull();

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getStatus()).isEqualTo(LoanStatus.REJECTED);
        assertThat(loanCaptor.getValue().getReviewedBy()).isEqualTo("reviewer123");
        assertThat(loanCaptor.getValue().getRejectionReason()).isEqualTo("Insufficient income");
        assertThat(loanCaptor.getValue().getReviewedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw exception when rejecting non-existent loan")
    void should_ThrowException_When_RejectingNonExistentLoan() {
        // Given
        when(loanRepository.findByLoanId("LON-NOTFOUND")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> loanService.rejectLoan("LON-NOTFOUND", "reviewer123", "Reason"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Loan not found");

        verify(loanRepository).findByLoanId("LON-NOTFOUND");
        verify(loanRepository, never()).save(any());
    }

    // ==================== DISBURSE LOAN TESTS ====================

    @Test
    @DisplayName("Should disburse loan successfully when approved")
    void should_DisburseLoanSuccessfully_When_LoanIsApproved() {
        // Given
        sampleLoan.setStatus(LoanStatus.APPROVED);
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        LoanResponse response = loanService.disburseLoan("LON-ABC123456789", "TRF-XYZ987654321");

        // Then
        assertThat(response).isNotNull();

        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());
        assertThat(loanCaptor.getValue().getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loanCaptor.getValue().getDisbursementReference()).isEqualTo("TRF-XYZ987654321");
        assertThat(loanCaptor.getValue().getDisbursedAt()).isNotNull();
        assertThat(loanCaptor.getValue().getStartDate()).isNotNull();
        assertThat(loanCaptor.getValue().getOutstandingBalance()).isEqualByComparingTo(sampleLoan.getTotalAmount());
        assertThat(loanCaptor.getValue().getNextPaymentDate()).isNotNull();
        assertThat(loanCaptor.getValue().getEndDate()).isNotNull();
    }

    @Test
    @DisplayName("Should throw exception when disbursing non-approved loan")
    void should_ThrowException_When_DisbursingNonApprovedLoan() {
        // Given
        sampleLoan.setStatus(LoanStatus.PENDING);
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));

        // When & Then
        assertThatThrownBy(() -> loanService.disburseLoan("LON-ABC123456789", "TRF-XYZ987654321"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Loan must be approved before disbursement");

        verify(loanRepository).findByLoanId("LON-ABC123456789");
        verify(loanRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when disbursing non-existent loan")
    void should_ThrowException_When_DisbursingNonExistentLoan() {
        // Given
        when(loanRepository.findByLoanId("LON-NOTFOUND")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> loanService.disburseLoan("LON-NOTFOUND", "TRF-XYZ987654321"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Loan not found");

        verify(loanRepository).findByLoanId("LON-NOTFOUND");
        verify(loanRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should set next payment date to 30 days from now when disbursing")
    void should_SetNextPaymentDate_When_Disbursing() {
        // Given
        sampleLoan.setStatus(LoanStatus.APPROVED);
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        loanService.disburseLoan("LON-ABC123456789", "TRF-XYZ987654321");

        // Then
        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());

        LocalDateTime nextPaymentDate = loanCaptor.getValue().getNextPaymentDate();
        assertThat(nextPaymentDate).isNotNull();
        assertThat(nextPaymentDate).isAfter(LocalDateTime.now().plusDays(29));
        assertThat(nextPaymentDate).isBefore(LocalDateTime.now().plusDays(31));
    }

    @Test
    @DisplayName("Should set end date based on term months when disbursing")
    void should_SetEndDateBasedOnTermMonths_When_Disbursing() {
        // Given
        sampleLoan.setStatus(LoanStatus.APPROVED);
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(sampleLoan);

        // When
        loanService.disburseLoan("LON-ABC123456789", "TRF-XYZ987654321");

        // Then
        ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(loanCaptor.capture());

        LocalDateTime endDate = loanCaptor.getValue().getEndDate();
        assertThat(endDate).isNotNull();
        assertThat(endDate).isAfter(LocalDateTime.now().plusMonths(35));
        assertThat(endDate).isBefore(LocalDateTime.now().plusMonths(37));
    }

    // ==================== MAP TO RESPONSE TESTS ====================

    @Test
    @DisplayName("Should map all loan fields to response correctly")
    void should_MapAllFields_When_ConvertingToResponse() {
        // Given
        when(loanRepository.findByLoanId("LON-ABC123456789")).thenReturn(Optional.of(sampleLoan));

        // When
        LoanResponse response = loanService.getLoan("LON-ABC123456789");

        // Then
        assertThat(response.getLoanId()).isEqualTo(sampleLoan.getLoanId());
        assertThat(response.getCustomerId()).isEqualTo(sampleLoan.getCustomerId());
        assertThat(response.getAccountNumber()).isEqualTo(sampleLoan.getAccountNumber());
        assertThat(response.getLoanType()).isEqualTo(sampleLoan.getLoanType());
        assertThat(response.getAmount()).isEqualByComparingTo(sampleLoan.getAmount());
        assertThat(response.getInterestRate()).isEqualByComparingTo(sampleLoan.getInterestRate());
        assertThat(response.getTermMonths()).isEqualTo(sampleLoan.getTermMonths());
        assertThat(response.getMonthlyPayment()).isEqualByComparingTo(sampleLoan.getMonthlyPayment());
        assertThat(response.getTotalAmount()).isEqualByComparingTo(sampleLoan.getTotalAmount());
        assertThat(response.getStatus()).isEqualTo(sampleLoan.getStatus());
        assertThat(response.getCreditScore()).isEqualTo(sampleLoan.getCreditScore());
    }
}
