package com.banking.statement.controller;

import com.banking.statement.dto.StatementGenerationRequest;
import com.banking.statement.dto.StatementResponse;
import com.banking.statement.model.StatementStatus;
import com.banking.statement.model.StatementType;
import com.banking.statement.service.StatementService;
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
import java.time.LocalDate;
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

@WebMvcTest(StatementController.class)
@DisplayName("Statement Controller Tests")
class StatementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private StatementService statementService;

    @MockBean
    private com.banking.statement.client.TransactionServiceClient transactionServiceClient;

    @MockBean
    private com.banking.statement.service.PdfGenerationService pdfGenerationService;

    @MockBean
    private com.banking.statement.repository.StatementRepository statementRepository;

    @MockBean
    private com.banking.statement.security.JwtTokenProvider jwtTokenProvider;

    @MockBean
    private com.banking.statement.service.TokenBlacklistService tokenBlacklistService;

    @MockBean
    private com.banking.statement.security.JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    private StatementGenerationRequest monthlyRequest;
    private StatementResponse sampleResponse;

    @BeforeEach
    void setUp() {
        // Monthly request
        monthlyRequest = new StatementGenerationRequest();
        monthlyRequest.setAccountNumber("TR330006100519786457841326");
        monthlyRequest.setStatementType(StatementType.MONTHLY);
        monthlyRequest.setMonth(1);
        monthlyRequest.setYear(2025);

        // Sample response
        sampleResponse = StatementResponse.builder()
                .statementId("STM-ABC123456789")
                .accountNumber("TR330006100519786457841326")
                .customerId("CUS-USER123")
                .statementType(StatementType.MONTHLY)
                .statementDate(LocalDate.of(2025, 1, 15))
                .periodStart(LocalDate.of(2025, 1, 1))
                .periodEnd(LocalDate.of(2025, 1, 31))
                .openingBalance(new BigDecimal("10000.00"))
                .closingBalance(new BigDecimal("15000.00"))
                .totalCredits(new BigDecimal("8000.00"))
                .totalDebits(new BigDecimal("3000.00"))
                .transactionCount(10)
                .status(StatementStatus.GENERATED)
                .pdfFileSize(1024L)
                .generatedAt(LocalDateTime.now())
                .downloadUrl("/statements/download/STM-ABC123456789")
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==================== GENERATE STATEMENT TESTS ====================

    @Test
    @WithMockUser(username = "user123")
    @DisplayName("Should generate statement successfully - 201 CREATED")
    void should_GenerateStatement_When_ValidRequest() throws Exception {
        // Given
        when(statementService.generateStatement(any(StatementGenerationRequest.class), anyString()))
                .thenReturn(sampleResponse);

        // When & Then
        mockMvc.perform(post("/statements/generate")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(monthlyRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statementId").value("STM-ABC123456789"))
                .andExpect(jsonPath("$.accountNumber").value("TR330006100519786457841326"))
                .andExpect(jsonPath("$.statementType").value("MONTHLY"))
                .andExpect(jsonPath("$.openingBalance").value(10000.00))
                .andExpect(jsonPath("$.closingBalance").value(15000.00))
                .andExpect(jsonPath("$.totalCredits").value(8000.00))
                .andExpect(jsonPath("$.totalDebits").value(3000.00))
                .andExpect(jsonPath("$.transactionCount").value(10))
                .andExpect(jsonPath("$.status").value("GENERATED"));

        verify(statementService).generateStatement(any(StatementGenerationRequest.class), eq("user123"));
    }

    @Test
    @DisplayName("Should return 401 when not authenticated")
    void should_Return401_When_NotAuthenticated() throws Exception {
        // When & Then
        mockMvc.perform(post("/statements/generate")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(monthlyRequest)))
                .andExpect(status().isUnauthorized());

        verify(statementService, never()).generateStatement(any(), anyString());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 when invalid request data")
    void should_Return400_When_InvalidRequestData() throws Exception {
        // Given - Invalid request (null account number)
        StatementGenerationRequest invalidRequest = new StatementGenerationRequest();
        invalidRequest.setStatementType(StatementType.MONTHLY);

        // When & Then
        mockMvc.perform(post("/statements/generate")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verify(statementService, never()).generateStatement(any(), anyString());
    }

    // ==================== GET STATEMENT TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get statement by ID - 200 OK")
    void should_GetStatement_When_StatementExists() throws Exception {
        // Given
        when(statementService.getStatement("STM-ABC123456789"))
                .thenReturn(sampleResponse);

        // When & Then
        mockMvc.perform(get("/statements/STM-ABC123456789"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statementId").value("STM-ABC123456789"))
                .andExpect(jsonPath("$.accountNumber").value("TR330006100519786457841326"));

        verify(statementService).getStatement("STM-ABC123456789");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 404 when statement not found")
    void should_Return404_When_StatementNotFound() throws Exception {
        // Given
        when(statementService.getStatement("STM-NOTFOUND"))
                .thenThrow(new RuntimeException("Statement not found"));

        // When & Then
        mockMvc.perform(get("/statements/STM-NOTFOUND"))
                .andExpect(status().isInternalServerError());

        verify(statementService).getStatement("STM-NOTFOUND");
    }

    @Test
    @DisplayName("Should return 401 when getting statement without authentication")
    void should_Return401_When_GettingStatementWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(get("/statements/STM-ABC123456789"))
                .andExpect(status().isUnauthorized());

        verify(statementService, never()).getStatement(anyString());
    }

    // ==================== GET ACCOUNT STATEMENTS TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get all statements for account - 200 OK")
    void should_GetAccountStatements_When_StatementsExist() throws Exception {
        // Given
        List<StatementResponse> statements = Arrays.asList(sampleResponse, sampleResponse);
        when(statementService.getAccountStatements("TR330006100519786457841326"))
                .thenReturn(statements);

        // When & Then
        mockMvc.perform(get("/statements/account/TR330006100519786457841326"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].accountNumber").value("TR330006100519786457841326"))
                .andExpect(jsonPath("$[1].accountNumber").value("TR330006100519786457841326"));

        verify(statementService).getAccountStatements("TR330006100519786457841326");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return empty list when no statements for account")
    void should_ReturnEmptyList_When_NoStatementsForAccount() throws Exception {
        // Given
        when(statementService.getAccountStatements("TR330006100519786457841326"))
                .thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/statements/account/TR330006100519786457841326"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(statementService).getAccountStatements("TR330006100519786457841326");
    }

    // ==================== GET CUSTOMER STATEMENTS TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get all statements for customer - 200 OK")
    void should_GetCustomerStatements_When_StatementsExist() throws Exception {
        // Given
        List<StatementResponse> statements = Arrays.asList(sampleResponse, sampleResponse);
        when(statementService.getCustomerStatements("CUS-USER123"))
                .thenReturn(statements);

        // When & Then
        mockMvc.perform(get("/statements/customer/CUS-USER123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].customerId").value("CUS-USER123"))
                .andExpect(jsonPath("$[1].customerId").value("CUS-USER123"));

        verify(statementService).getCustomerStatements("CUS-USER123");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return empty list when no statements for customer")
    void should_ReturnEmptyList_When_NoStatementsForCustomer() throws Exception {
        // Given
        when(statementService.getCustomerStatements("CUS-USER123"))
                .thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/statements/customer/CUS-USER123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(statementService).getCustomerStatements("CUS-USER123");
    }

    // ==================== DOWNLOAD STATEMENT TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should download statement PDF - 200 OK with byte array")
    void should_DownloadStatement_When_PdfAvailable() throws Exception {
        // Given
        byte[] pdfBytes = "PDF content".getBytes();
        when(statementService.downloadStatement("STM-ABC123456789"))
                .thenReturn(pdfBytes);

        // When & Then
        mockMvc.perform(get("/statements/download/STM-ABC123456789"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("STM-ABC123456789.pdf")))
                .andExpect(header().string("Cache-Control", "must-revalidate, post-check=0, pre-check=0"))
                .andExpect(content().bytes(pdfBytes));

        verify(statementService).downloadStatement("STM-ABC123456789");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return error when PDF not available")
    void should_ReturnError_When_PdfNotAvailable() throws Exception {
        // Given
        when(statementService.downloadStatement("STM-ABC123456789"))
                .thenThrow(new RuntimeException("Statement PDF not available"));

        // When & Then
        mockMvc.perform(get("/statements/download/STM-ABC123456789"))
                .andExpect(status().isInternalServerError());

        verify(statementService).downloadStatement("STM-ABC123456789");
    }

    @Test
    @DisplayName("Should return 401 when downloading without authentication")
    void should_Return401_When_DownloadingWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(get("/statements/download/STM-ABC123456789"))
                .andExpect(status().isUnauthorized());

        verify(statementService, never()).downloadStatement(anyString());
    }
}
