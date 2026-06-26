package com.banking.loan.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Loan Entity Tests")
class LoanTest {

    private Loan loan;

    @BeforeEach
    void setUp() {
        loan = Loan.builder()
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
                .outstandingBalance(new BigDecimal("56773.08"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ==================== BUILDER PATTERN TESTS ====================

    @Test
    @DisplayName("Should create loan using builder with all fields")
    void should_CreateLoan_When_UsingBuilderWithAllFields() {
        // Given & When
        Loan newLoan = Loan.builder()
                .loanId("LON-TEST123456789")
                .customerId("CUS-TEST")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.HOME)
                .amount(new BigDecimal("200000.00"))
                .interestRate(new BigDecimal("5.50"))
                .termMonths(240)
                .monthlyPayment(new BigDecimal("1377.68"))
                .totalInterest(new BigDecimal("130643.20"))
                .totalAmount(new BigDecimal("330643.20"))
                .creditScore(780)
                .riskLevel("LOW")
                .status(LoanStatus.APPROVED)
                .approvedBy("manager123")
                .approvedAt(LocalDateTime.now())
                .build();

        // Then
        assertThat(newLoan).isNotNull();
        assertThat(newLoan.getLoanId()).isEqualTo("LON-TEST123456789");
        assertThat(newLoan.getCustomerId()).isEqualTo("CUS-TEST");
        assertThat(newLoan.getLoanType()).isEqualTo(LoanType.HOME);
        assertThat(newLoan.getAmount()).isEqualByComparingTo(new BigDecimal("200000.00"));
        assertThat(newLoan.getStatus()).isEqualTo(LoanStatus.APPROVED);
    }

    @Test
    @DisplayName("Should create loan with default values for optional fields")
    void should_CreateLoan_When_UsingBuilderWithMinimalFields() {
        // Given & When
        Loan minimalLoan = Loan.builder()
                .loanId("LON-MIN123456789")
                .customerId("CUS-MIN")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.PERSONAL)
                .amount(new BigDecimal("10000.00"))
                .interestRate(new BigDecimal("7.00"))
                .termMonths(12)
                .status(LoanStatus.PENDING)
                .build();

        // Then
        assertThat(minimalLoan).isNotNull();
        assertThat(minimalLoan.getLoanId()).isEqualTo("LON-MIN123456789");
        assertThat(minimalLoan.getPaymentsMade()).isEqualTo(0);
        assertThat(minimalLoan.getAmountPaid()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ==================== IS PENDING TESTS ====================

    @Test
    @DisplayName("Should return true when loan status is PENDING")
    void should_ReturnTrue_When_StatusIsPending() {
        // Given
        loan.setStatus(LoanStatus.PENDING);

        // When
        boolean isPending = loan.isPending();

        // Then
        assertThat(isPending).isTrue();
    }

    @Test
    @DisplayName("Should return true when loan status is UNDER_REVIEW")
    void should_ReturnTrue_When_StatusIsUnderReview() {
        // Given
        loan.setStatus(LoanStatus.UNDER_REVIEW);

        // When
        boolean isPending = loan.isPending();

        // Then
        assertThat(isPending).isTrue();
    }

    @Test
    @DisplayName("Should return false when loan status is APPROVED")
    void should_ReturnFalse_When_StatusIsApproved() {
        // Given
        loan.setStatus(LoanStatus.APPROVED);

        // When
        boolean isPending = loan.isPending();

        // Then
        assertThat(isPending).isFalse();
    }

    @Test
    @DisplayName("Should return false when loan status is REJECTED")
    void should_ReturnFalse_When_StatusIsRejected() {
        // Given
        loan.setStatus(LoanStatus.REJECTED);

        // When
        boolean isPending = loan.isPending();

        // Then
        assertThat(isPending).isFalse();
    }

    // ==================== IS ACTIVE TESTS ====================

    @Test
    @DisplayName("Should return true when loan status is ACTIVE")
    void should_ReturnTrue_When_StatusIsActive() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);

        // When
        boolean isActive = loan.isActive();

        // Then
        assertThat(isActive).isTrue();
    }

    @Test
    @DisplayName("Should return true when loan status is DISBURSED")
    void should_ReturnTrue_When_StatusIsDisbursed() {
        // Given
        loan.setStatus(LoanStatus.DISBURSED);

        // When
        boolean isActive = loan.isActive();

        // Then
        assertThat(isActive).isTrue();
    }

    @Test
    @DisplayName("Should return false when loan status is PENDING")
    void should_ReturnFalse_When_StatusIsPendingForActive() {
        // Given
        loan.setStatus(LoanStatus.PENDING);

        // When
        boolean isActive = loan.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    @Test
    @DisplayName("Should return false when loan status is PAID_OFF")
    void should_ReturnFalse_When_StatusIsPaidOff() {
        // Given
        loan.setStatus(LoanStatus.PAID_OFF);

        // When
        boolean isActive = loan.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    // ==================== IS COMPLETED TESTS ====================

    @Test
    @DisplayName("Should return true when loan status is PAID_OFF")
    void should_ReturnTrue_When_StatusIsPaidOffForCompleted() {
        // Given
        loan.setStatus(LoanStatus.PAID_OFF);

        // When
        boolean isCompleted = loan.isCompleted();

        // Then
        assertThat(isCompleted).isTrue();
    }

    @Test
    @DisplayName("Should return true when loan status is REJECTED")
    void should_ReturnTrue_When_StatusIsRejectedForCompleted() {
        // Given
        loan.setStatus(LoanStatus.REJECTED);

        // When
        boolean isCompleted = loan.isCompleted();

        // Then
        assertThat(isCompleted).isTrue();
    }

    @Test
    @DisplayName("Should return true when loan status is CANCELLED")
    void should_ReturnTrue_When_StatusIsCancelled() {
        // Given
        loan.setStatus(LoanStatus.CANCELLED);

        // When
        boolean isCompleted = loan.isCompleted();

        // Then
        assertThat(isCompleted).isTrue();
    }

    @Test
    @DisplayName("Should return true when loan status is DEFAULTED")
    void should_ReturnTrue_When_StatusIsDefaulted() {
        // Given
        loan.setStatus(LoanStatus.DEFAULTED);

        // When
        boolean isCompleted = loan.isCompleted();

        // Then
        assertThat(isCompleted).isTrue();
    }

    @Test
    @DisplayName("Should return false when loan status is ACTIVE for completed")
    void should_ReturnFalse_When_StatusIsActiveForCompleted() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);

        // When
        boolean isCompleted = loan.isCompleted();

        // Then
        assertThat(isCompleted).isFalse();
    }

    // ==================== APPROVE METHOD TESTS ====================

    @Test
    @DisplayName("Should approve loan and set approval details")
    void should_SetApprovalDetails_When_ApprovingLoan() {
        // Given
        loan.setStatus(LoanStatus.PENDING);
        LocalDateTime beforeApproval = LocalDateTime.now().minusSeconds(1);

        // When
        loan.approve("manager123");

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(loan.getApprovedBy()).isEqualTo("manager123");
        assertThat(loan.getApprovedAt()).isNotNull();
        assertThat(loan.getApprovedAt()).isAfter(beforeApproval);
        assertThat(loan.getApprovedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should update approval when approving already approved loan")
    void should_UpdateApproval_When_ApprovingAgain() {
        // Given
        loan.approve("manager123");
        LocalDateTime firstApprovalTime = loan.getApprovedAt();

        // When
        try {
            Thread.sleep(10); // Small delay to ensure different timestamp
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        loan.approve("admin456");

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(loan.getApprovedBy()).isEqualTo("admin456");
        assertThat(loan.getApprovedAt()).isAfter(firstApprovalTime);
    }

    // ==================== REJECT METHOD TESTS ====================

    @Test
    @DisplayName("Should reject loan and set rejection details")
    void should_SetRejectionDetails_When_RejectingLoan() {
        // Given
        loan.setStatus(LoanStatus.PENDING);
        LocalDateTime beforeRejection = LocalDateTime.now().minusSeconds(1);

        // When
        loan.reject("reviewer123", "Insufficient income");

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.REJECTED);
        assertThat(loan.getReviewedBy()).isEqualTo("reviewer123");
        assertThat(loan.getRejectionReason()).isEqualTo("Insufficient income");
        assertThat(loan.getReviewedAt()).isNotNull();
        assertThat(loan.getReviewedAt()).isAfter(beforeRejection);
        assertThat(loan.getReviewedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should update rejection reason when rejecting again")
    void should_UpdateRejection_When_RejectingAgain() {
        // Given
        loan.reject("reviewer123", "Bad credit");

        // When
        loan.reject("reviewer456", "High risk");

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.REJECTED);
        assertThat(loan.getReviewedBy()).isEqualTo("reviewer456");
        assertThat(loan.getRejectionReason()).isEqualTo("High risk");
    }

    // ==================== DISBURSE METHOD TESTS ====================

    @Test
    @DisplayName("Should disburse loan and set disbursement details")
    void should_SetDisbursementDetails_When_DisbursingLoan() {
        // Given
        loan.setStatus(LoanStatus.APPROVED);
        LocalDateTime beforeDisburse = LocalDateTime.now().minusSeconds(1);

        // When
        loan.disburse("TRF-XYZ987654321");

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.DISBURSED);
        assertThat(loan.getDisbursementReference()).isEqualTo("TRF-XYZ987654321");
        assertThat(loan.getDisbursedAt()).isNotNull();
        assertThat(loan.getDisbursedAt()).isAfter(beforeDisburse);
        assertThat(loan.getDisbursedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
        assertThat(loan.getStartDate()).isNotNull();
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(loan.getTotalAmount());
    }

    @Test
    @DisplayName("Should set outstanding balance to total amount when disbursing")
    void should_SetOutstandingBalance_When_Disbursing() {
        // Given
        loan.setStatus(LoanStatus.APPROVED);
        loan.setTotalAmount(new BigDecimal("56773.08"));

        // When
        loan.disburse("TRF-ABC123");

        // Then
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(new BigDecimal("56773.08"));
    }

    // ==================== ACTIVATE METHOD TESTS ====================

    @Test
    @DisplayName("Should activate loan")
    void should_SetStatusToActive_When_Activating() {
        // Given
        loan.setStatus(LoanStatus.DISBURSED);

        // When
        loan.activate();

        // Then
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    // ==================== RECORD PAYMENT METHOD TESTS ====================

    @Test
    @DisplayName("Should record payment and update counters")
    void should_UpdatePaymentCounters_When_RecordingPayment() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setOutstandingBalance(new BigDecimal("56773.08"));
        loan.setPaymentsMade(0);
        loan.setAmountPaid(BigDecimal.ZERO);

        // When
        loan.recordPayment(new BigDecimal("1577.03"));

        // Then
        assertThat(loan.getPaymentsMade()).isEqualTo(1);
        assertThat(loan.getAmountPaid()).isEqualByComparingTo(new BigDecimal("1577.03"));
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(new BigDecimal("55196.05"));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should mark loan as paid off when full amount is paid")
    void should_MarkAsPaidOff_When_FullAmountPaid() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setOutstandingBalance(new BigDecimal("1577.03"));
        loan.setPaymentsMade(35);
        loan.setAmountPaid(new BigDecimal("55196.05"));

        // When
        loan.recordPayment(new BigDecimal("1577.03")); // Final payment

        // Then
        assertThat(loan.getPaymentsMade()).isEqualTo(36);
        assertThat(loan.getAmountPaid()).isEqualByComparingTo(new BigDecimal("56773.08"));
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.PAID_OFF);
    }

    @Test
    @DisplayName("Should mark loan as paid off when payment exceeds outstanding balance")
    void should_MarkAsPaidOff_When_PaymentExceedsBalance() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setOutstandingBalance(new BigDecimal("1000.00"));
        loan.setPaymentsMade(35);
        loan.setAmountPaid(new BigDecimal("55773.08"));

        // When
        loan.recordPayment(new BigDecimal("1500.00")); // Overpayment

        // Then
        assertThat(loan.getPaymentsMade()).isEqualTo(36);
        assertThat(loan.getAmountPaid()).isEqualByComparingTo(new BigDecimal("57273.08"));
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(new BigDecimal("-500.00"));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.PAID_OFF);
    }

    @Test
    @DisplayName("Should accumulate multiple payments correctly")
    void should_AccumulatePayments_When_RecordingMultiplePayments() {
        // Given
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setOutstandingBalance(new BigDecimal("56773.08"));
        loan.setPaymentsMade(0);
        loan.setAmountPaid(BigDecimal.ZERO);

        // When
        loan.recordPayment(new BigDecimal("1577.03")); // Payment 1
        loan.recordPayment(new BigDecimal("1577.03")); // Payment 2
        loan.recordPayment(new BigDecimal("1577.03")); // Payment 3

        // Then
        assertThat(loan.getPaymentsMade()).isEqualTo(3);
        assertThat(loan.getAmountPaid()).isEqualByComparingTo(new BigDecimal("4731.09"));
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(new BigDecimal("52041.99"));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    // ==================== SERIALIZABLE TESTS ====================

    @Test
    @DisplayName("Should serialize and deserialize loan successfully")
    void should_SerializeAndDeserialize_When_LoanImplementsSerializable() throws Exception {
        // Given
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);

        // When - Serialize
        oos.writeObject(loan);
        oos.close();

        // Then - Deserialize
        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        ObjectInputStream ois = new ObjectInputStream(bais);
        Loan deserializedLoan = (Loan) ois.readObject();
        ois.close();

        // Verify
        assertThat(deserializedLoan).isNotNull();
        assertThat(deserializedLoan.getLoanId()).isEqualTo(loan.getLoanId());
        assertThat(deserializedLoan.getCustomerId()).isEqualTo(loan.getCustomerId());
        assertThat(deserializedLoan.getAmount()).isEqualByComparingTo(loan.getAmount());
        assertThat(deserializedLoan.getStatus()).isEqualTo(loan.getStatus());
    }

    // ==================== BIGDECIMAL TESTS ====================

    @Test
    @DisplayName("Should handle BigDecimal comparisons correctly")
    void should_CompareBigDecimals_When_CheckingEquality() {
        // Given
        Loan loan1 = Loan.builder()
                .loanId("LON-1")
                .amount(new BigDecimal("50000.00"))
                .build();

        Loan loan2 = Loan.builder()
                .loanId("LON-2")
                .amount(new BigDecimal("50000.0"))
                .build();

        // When & Then
        assertThat(loan1.getAmount()).isEqualByComparingTo(loan2.getAmount());
        assertThat(loan1.getAmount().compareTo(loan2.getAmount())).isEqualTo(0);
    }

    @Test
    @DisplayName("Should preserve BigDecimal scale")
    void should_PreserveScale_When_UsingBigDecimal() {
        // Given
        loan.setAmount(new BigDecimal("12345.67"));
        loan.setInterestRate(new BigDecimal("8.99"));

        // When & Then
        assertThat(loan.getAmount().scale()).isEqualTo(2);
        assertThat(loan.getInterestRate().scale()).isEqualTo(2);
    }
}
