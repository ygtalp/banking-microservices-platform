package com.banking.fraud.controller;

import com.banking.fraud.dto.*;
import com.banking.fraud.model.FraudCheckStatus;
import com.banking.fraud.model.RiskLevel;
import com.banking.fraud.service.FraudDetectionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FraudDetectionController.class)
@DisplayName("FraudDetectionController Integration Tests")
class FraudDetectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FraudDetectionService fraudDetectionService;

    @MockBean
    private com.banking.fraud.service.TokenBlacklistService tokenBlacklistService;

    @MockBean
    private com.banking.fraud.security.JwtTokenProvider jwtTokenProvider;

    @MockBean
    private com.banking.fraud.security.JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    private FraudCheckRequest checkRequest;
    private FraudCheckResponse checkResponse;

    @BeforeEach
    void setUp() {
        checkRequest = FraudCheckRequest.builder()
                .transferReference("TRF-123")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("25000.00"))
                .build();

        checkResponse = FraudCheckResponse.builder()
                .checkId("FRD-123456789012")
                .transferReference("TRF-123")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("25000.00"))
                .riskScore(0)
                .riskLevel(RiskLevel.LOW)
                .status(FraudCheckStatus.PASSED)
                .reasons(Collections.emptyList())
                .checkedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockUser
    @DisplayName("Should perform fraud check successfully")
    void should_PerformFraudCheck_When_ValidRequest() throws Exception {
        // Arrange
        when(fraudDetectionService.performFraudCheck(any(FraudCheckRequest.class)))
                .thenReturn(checkResponse);

        // Act & Assert
        mockMvc.perform(post("/fraud-checks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checkId").value("FRD-123456789012"))
                .andExpect(jsonPath("$.riskScore").value(0))
                .andExpect(jsonPath("$.riskLevel").value("LOW"))
                .andExpect(jsonPath("$.status").value("PASSED"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get fraud check by ID successfully")
    void should_GetFraudCheck_When_ValidId() throws Exception {
        // Arrange
        when(fraudDetectionService.getFraudCheckById("FRD-123456789012"))
                .thenReturn(checkResponse);

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/FRD-123456789012")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkId").value("FRD-123456789012"))
                .andExpect(jsonPath("$.accountNumber").value("ACC-456"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get fraud checks by transfer reference")
    void should_GetFraudChecks_When_TransferReferenceProvided() throws Exception {
        // Arrange
        List<FraudCheckResponse> checks = Collections.singletonList(checkResponse);
        when(fraudDetectionService.getFraudChecksByTransfer("TRF-123"))
                .thenReturn(checks);

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/transfer/TRF-123")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].transferReference").value("TRF-123"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get fraud checks by account number")
    void should_GetFraudChecks_When_AccountNumberProvided() throws Exception {
        // Arrange
        List<FraudCheckResponse> checks = Collections.singletonList(checkResponse);
        when(fraudDetectionService.getFraudChecksByAccount("ACC-456"))
                .thenReturn(checks);

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/account/ACC-456")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].accountNumber").value("ACC-456"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get pending reviews")
    void should_GetPendingReviews_When_Called() throws Exception {
        // Arrange
        FraudCheckResponse flagged = FraudCheckResponse.builder()
                .checkId("FRD-FLAG")
                .transferReference("TRF-FLAG")
                .accountNumber("ACC-1")
                .amount(BigDecimal.TEN)
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .status(FraudCheckStatus.FLAGGED)
                .checkedAt(LocalDateTime.now())
                .build();

        when(fraudDetectionService.getPendingReviews())
                .thenReturn(Collections.singletonList(flagged));

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/pending-review")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].status").value("FLAGGED"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should review fraud check successfully")
    void should_ReviewFraudCheck_When_ValidRequest() throws Exception {
        // Arrange
        ReviewRequest reviewRequest = ReviewRequest.builder()
                .status(FraudCheckStatus.CLEARED)
                .reviewedBy("reviewer123")
                .reviewNotes("Legitimate transaction")
                .build();

        FraudCheckResponse reviewed = FraudCheckResponse.builder()
                .checkId("FRD-123456789012")
                .transferReference("TRF-123")
                .accountNumber("ACC-456")
                .amount(new BigDecimal("25000.00"))
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .status(FraudCheckStatus.CLEARED)
                .reviewedBy("reviewer123")
                .reviewedAt(LocalDateTime.now())
                .reviewNotes("Legitimate transaction")
                .checkedAt(LocalDateTime.now())
                .build();

        when(fraudDetectionService.reviewFraudCheck(anyString(), any(ReviewRequest.class)))
                .thenReturn(reviewed);

        // Act & Assert
        mockMvc.perform(post("/fraud-checks/FRD-123456789012/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLEARED"))
                .andExpect(jsonPath("$.reviewedBy").value("reviewer123"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get risk score by account number")
    void should_GetRiskScore_When_AccountNumberProvided() throws Exception {
        // Arrange
        RiskScoreResponse riskScore = RiskScoreResponse.builder()
                .accountNumber("ACC-456")
                .currentScore(10)
                .riskLevel(RiskLevel.LOW)
                .totalChecks(5L)
                .flaggedCount(0L)
                .blockedCount(0L)
                .lastCheckAt(LocalDateTime.now())
                .build();

        when(fraudDetectionService.getRiskScore("ACC-456"))
                .thenReturn(riskScore);

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/risk-score/ACC-456")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("ACC-456"))
                .andExpect(jsonPath("$.currentScore").value(10))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get high risk accounts")
    void should_GetHighRiskAccounts_When_Called() throws Exception {
        // Arrange
        RiskScoreResponse highRisk = RiskScoreResponse.builder()
                .accountNumber("ACC-HIGH")
                .currentScore(85)
                .riskLevel(RiskLevel.CRITICAL)
                .totalChecks(100L)
                .flaggedCount(40L)
                .blockedCount(10L)
                .build();

        when(fraudDetectionService.getHighRiskAccounts())
                .thenReturn(Collections.singletonList(highRisk));

        // Act & Assert
        mockMvc.perform(get("/fraud-checks/high-risk-accounts")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].riskLevel").value("CRITICAL"));
    }

    @Test
    @DisplayName("Should return 401 when not authenticated")
    void should_Return401_When_NotAuthenticated() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/fraud-checks/FRD-123"))
                .andExpect(status().isUnauthorized());
    }
}
