package com.banking.loan.controller;

import com.banking.loan.dto.LoanApplicationRequest;
import com.banking.loan.dto.LoanResponse;
import com.banking.loan.model.LoanStatus;
import com.banking.loan.model.LoanType;
import com.banking.loan.service.LoanService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = LoanController.class,
    excludeAutoConfiguration = {
        org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration.class,
        org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration.class
    })
@Import(com.banking.loan.config.SecurityConfig.class)
@DisplayName("Loan Controller Integration Tests")
class LoanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LoanService loanService;

    private LoanApplicationRequest loanApplicationRequest;
    private LoanResponse loanResponse;

    @BeforeEach
    void setUp() {
        loanApplicationRequest = new LoanApplicationRequest();
        loanApplicationRequest.setCustomerId("CUS-123456");
        loanApplicationRequest.setAccountNumber("TR330006100519786457841326");
        loanApplicationRequest.setLoanType(LoanType.PERSONAL);
        loanApplicationRequest.setAmount(new BigDecimal("50000.00"));
        loanApplicationRequest.setInterestRate(new BigDecimal("8.50"));
        loanApplicationRequest.setTermMonths(36);

        loanResponse = LoanResponse.builder()
                .loanId("LON-ABC123456789")
                .customerId("CUS-123456")
                .accountNumber("TR330006100519786457841326")
                .loanType(LoanType.PERSONAL)
                .amount(new BigDecimal("50000.00"))
                .interestRate(new BigDecimal("8.50"))
                .termMonths(36)
                .monthlyPayment(new BigDecimal("1577.03"))
                .totalAmount(new BigDecimal("56773.08"))
                .status(LoanStatus.PENDING)
                .creditScore(720)
                .createdAt(LocalDateTime.now())
                .paymentsMade(0)
                .amountPaid(BigDecimal.ZERO)
                .build();
    }

    // ==================== APPLY FOR LOAN TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should apply for loan successfully and return 201 CREATED")
    void should_ReturnCreated_When_ApplyingForLoan() throws Exception {
        // Given
        when(loanService.applyForLoan(any(LoanApplicationRequest.class))).thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loanApplicationRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loanId").value("LON-ABC123456789"))
                .andExpect(jsonPath("$.customerId").value("CUS-123456"))
                .andExpect(jsonPath("$.amount").value(50000.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.creditScore").value(720));

        verify(loanService).applyForLoan(any(LoanApplicationRequest.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 when loan amount is below minimum")
    void should_ReturnBadRequest_When_AmountBelowMinimum() throws Exception {
        // Given
        loanApplicationRequest.setAmount(new BigDecimal("500.00")); // Below 1000 minimum

        // When & Then
        mockMvc.perform(post("/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loanApplicationRequest)))
                .andExpect(status().isBadRequest());

        verify(loanService, never()).applyForLoan(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 when loan amount exceeds maximum")
    void should_ReturnBadRequest_When_AmountExceedsMaximum() throws Exception {
        // Given
        loanApplicationRequest.setAmount(new BigDecimal("1500000.00")); // Above 1000000 maximum

        // When & Then
        mockMvc.perform(post("/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loanApplicationRequest)))
                .andExpect(status().isBadRequest());

        verify(loanService, never()).applyForLoan(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 when term months is below minimum")
    void should_ReturnBadRequest_When_TermBelowMinimum() throws Exception {
        // Given
        loanApplicationRequest.setTermMonths(3); // Below 6 months minimum

        // When & Then
        mockMvc.perform(post("/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loanApplicationRequest)))
                .andExpect(status().isBadRequest());

        verify(loanService, never()).applyForLoan(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 when required fields are missing")
    void should_ReturnBadRequest_When_RequiredFieldsMissing() throws Exception {
        // Given
        LoanApplicationRequest invalidRequest = new LoanApplicationRequest();
        // No fields set - all required fields missing

        // When & Then
        mockMvc.perform(post("/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verify(loanService, never()).applyForLoan(any());
    }

    // ==================== GET LOAN BY ID TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get loan by ID successfully and return 200 OK")
    void should_ReturnOk_When_GettingLoanById() throws Exception {
        // Given
        when(loanService.getLoan("LON-ABC123456789")).thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(get("/loans/LON-ABC123456789")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanId").value("LON-ABC123456789"))
                .andExpect(jsonPath("$.customerId").value("CUS-123456"))
                .andExpect(jsonPath("$.amount").value(50000.00));

        verify(loanService).getLoan("LON-ABC123456789");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 500 when loan not found")
    void should_ReturnServerError_When_LoanNotFound() throws Exception {
        // Given
        when(loanService.getLoan("LON-NOTFOUND")).thenThrow(new RuntimeException("Loan not found: LON-NOTFOUND"));

        // When & Then
        mockMvc.perform(get("/loans/LON-NOTFOUND")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        verify(loanService).getLoan("LON-NOTFOUND");
    }

    // ==================== GET CUSTOMER LOANS TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get customer loans successfully and return 200 OK")
    void should_ReturnOk_When_GettingCustomerLoans() throws Exception {
        // Given
        LoanResponse loan1 = LoanResponse.builder()
                .loanId("LON-111111111111")
                .customerId("CUS-123456")
                .amount(new BigDecimal("30000.00"))
                .status(LoanStatus.ACTIVE)
                .build();

        LoanResponse loan2 = LoanResponse.builder()
                .loanId("LON-222222222222")
                .customerId("CUS-123456")
                .amount(new BigDecimal("50000.00"))
                .status(LoanStatus.PENDING)
                .build();

        List<LoanResponse> loans = Arrays.asList(loan1, loan2);
        when(loanService.getCustomerLoans("CUS-123456")).thenReturn(loans);

        // When & Then
        mockMvc.perform(get("/loans/customer/CUS-123456")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].loanId").value("LON-111111111111"))
                .andExpect(jsonPath("$[1].loanId").value("LON-222222222222"));

        verify(loanService).getCustomerLoans("CUS-123456");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return empty list when customer has no loans")
    void should_ReturnEmptyList_When_CustomerHasNoLoans() throws Exception {
        // Given
        when(loanService.getCustomerLoans("CUS-NOLOANS")).thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/loans/customer/CUS-NOLOANS")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(loanService).getCustomerLoans("CUS-NOLOANS");
    }

    // ==================== APPROVE LOAN TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should approve loan successfully with ADMIN role and return 200 OK")
    void should_ReturnOk_When_ApprovingLoanAsAdmin() throws Exception {
        // Given
        loanResponse.setStatus(LoanStatus.APPROVED);
        when(loanService.approveLoan("LON-ABC123456789", "admin123")).thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/approve")
                        .with(csrf())
                        .param("approvedBy", "admin123")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanId").value("LON-ABC123456789"))
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(loanService).approveLoan("LON-ABC123456789", "admin123");
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    @DisplayName("Should approve loan successfully with MANAGER role and return 200 OK")
    void should_ReturnOk_When_ApprovingLoanAsManager() throws Exception {
        // Given
        loanResponse.setStatus(LoanStatus.APPROVED);
        when(loanService.approveLoan("LON-ABC123456789", "manager123")).thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/approve")
                        .with(csrf())
                        .param("approvedBy", "manager123")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(loanService).approveLoan("LON-ABC123456789", "manager123");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("Should return 403 when approving loan with CUSTOMER role")
    void should_ReturnForbidden_When_ApprovingLoanAsCustomer() throws Exception {
        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/approve")
                        .with(csrf())
                        .param("approvedBy", "customer123")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(loanService, never()).approveLoan(anyString(), anyString());
    }

    // ==================== REJECT LOAN TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should reject loan successfully with ADMIN role and return 200 OK")
    void should_ReturnOk_When_RejectingLoanAsAdmin() throws Exception {
        // Given
        loanResponse.setStatus(LoanStatus.REJECTED);
        when(loanService.rejectLoan("LON-ABC123456789", "admin123", "Insufficient income"))
                .thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/reject")
                        .with(csrf())
                        .param("reviewedBy", "admin123")
                        .param("reason", "Insufficient income")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanId").value("LON-ABC123456789"))
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(loanService).rejectLoan("LON-ABC123456789", "admin123", "Insufficient income");
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    @DisplayName("Should reject loan successfully with MANAGER role and return 200 OK")
    void should_ReturnOk_When_RejectingLoanAsManager() throws Exception {
        // Given
        loanResponse.setStatus(LoanStatus.REJECTED);
        when(loanService.rejectLoan("LON-ABC123456789", "manager123", "High risk"))
                .thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/reject")
                        .with(csrf())
                        .param("reviewedBy", "manager123")
                        .param("reason", "High risk")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(loanService).rejectLoan("LON-ABC123456789", "manager123", "High risk");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("Should return 403 when rejecting loan with CUSTOMER role")
    void should_ReturnForbidden_When_RejectingLoanAsCustomer() throws Exception {
        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/reject")
                        .with(csrf())
                        .param("reviewedBy", "customer123")
                        .param("reason", "Some reason")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(loanService, never()).rejectLoan(anyString(), anyString(), anyString());
    }

    // ==================== DISBURSE LOAN TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should disburse loan successfully with ADMIN role and return 200 OK")
    void should_ReturnOk_When_DisbursingLoanAsAdmin() throws Exception {
        // Given
        loanResponse.setStatus(LoanStatus.DISBURSED);
        when(loanService.disburseLoan("LON-ABC123456789", "TRF-XYZ987654321"))
                .thenReturn(loanResponse);

        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/disburse")
                        .with(csrf())
                        .param("transferReference", "TRF-XYZ987654321")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanId").value("LON-ABC123456789"))
                .andExpect(jsonPath("$.status").value("DISBURSED"));

        verify(loanService).disburseLoan("LON-ABC123456789", "TRF-XYZ987654321");
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    @DisplayName("Should return 403 when disbursing loan with MANAGER role")
    void should_ReturnForbidden_When_DisbursingLoanAsManager() throws Exception {
        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/disburse")
                        .with(csrf())
                        .param("transferReference", "TRF-XYZ987654321")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(loanService, never()).disburseLoan(anyString(), anyString());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("Should return 403 when disbursing loan with CUSTOMER role")
    void should_ReturnForbidden_When_DisbursingLoanAsCustomer() throws Exception {
        // When & Then
        mockMvc.perform(post("/loans/LON-ABC123456789/disburse")
                        .with(csrf())
                        .param("transferReference", "TRF-XYZ987654321")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(loanService, never()).disburseLoan(anyString(), anyString());
    }
}
