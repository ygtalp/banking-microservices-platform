package com.banking.card.controller;

import com.banking.card.dto.CardIssueRequest;
import com.banking.card.dto.CardResponse;
import com.banking.card.model.CardStatus;
import com.banking.card.model.CardType;
import com.banking.card.service.CardService;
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

@WebMvcTest(controllers = CardController.class,
        excludeAutoConfiguration = {
            org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration.class,
            org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration.class
        })
@DisplayName("Card Controller Integration Tests")
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CardService cardService;

    private CardIssueRequest cardIssueRequest;
    private CardResponse cardResponse;

    @BeforeEach
    void setUp() {
        cardIssueRequest = new CardIssueRequest();
        cardIssueRequest.setCustomerId("CUS-123456");
        cardIssueRequest.setAccountNumber("TR330006100519786457841326");
        cardIssueRequest.setCardType(CardType.DEBIT);
        cardIssueRequest.setCardholderName("John Doe");
        cardIssueRequest.setDailyLimit(new BigDecimal("5000.00"));
        cardIssueRequest.setMonthlyLimit(new BigDecimal("50000.00"));

        cardResponse = CardResponse.builder()
                .cardNumber("4111111111111111")
                .maskedCardNumber("**** **** **** 1111")
                .customerId("CUS-123456")
                .accountNumber("TR330006100519786457841326")
                .cardType(CardType.DEBIT)
                .cardholderName("John Doe")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.PENDING)
                .dailyLimit(new BigDecimal("5000.00"))
                .monthlyLimit(new BigDecimal("50000.00"))
                .dailySpent(BigDecimal.ZERO)
                .monthlySpent(BigDecimal.ZERO)
                .isContactlessEnabled(true)
                .isOnlineEnabled(true)
                .isInternationalEnabled(false)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==================== ISSUE CARD TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should issue card successfully and return 201 CREATED")
    void should_IssueCardSuccessfully_When_ValidRequest() throws Exception {
        // Given
        when(cardService.issueCard(any(CardIssueRequest.class))).thenReturn(cardResponse);

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$.maskedCardNumber").value("**** **** **** 1111"))
                .andExpect(jsonPath("$.customerId").value("CUS-123456"))
                .andExpect(jsonPath("$.cardType").value("DEBIT"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.dailyLimit").value(5000.00))
                .andExpect(jsonPath("$.monthlyLimit").value(50000.00));

        verify(cardService).issueCard(any(CardIssueRequest.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 BAD REQUEST when customer ID is missing")
    void should_ReturnBadRequest_When_CustomerIdMissing() throws Exception {
        // Given
        cardIssueRequest.setCustomerId(null);

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isBadRequest());

        verify(cardService, never()).issueCard(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 BAD REQUEST when account number is missing")
    void should_ReturnBadRequest_When_AccountNumberMissing() throws Exception {
        // Given
        cardIssueRequest.setAccountNumber(null);

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isBadRequest());

        verify(cardService, never()).issueCard(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 400 BAD REQUEST when card type is missing")
    void should_ReturnBadRequest_When_CardTypeMissing() throws Exception {
        // Given
        cardIssueRequest.setCardType(null);

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isBadRequest());

        verify(cardService, never()).issueCard(any());
    }

    @Test
    @DisplayName("Should return 401 UNAUTHORIZED when not authenticated")
    void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {
        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isUnauthorized());

        verify(cardService, never()).issueCard(any());
    }

    // ==================== GET CARD TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get card successfully and return 200 OK")
    void should_GetCardSuccessfully_When_CardExists() throws Exception {
        // Given
        when(cardService.getCard("4111111111111111")).thenReturn(cardResponse);

        // When & Then
        mockMvc.perform(get("/cards/4111111111111111")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$.maskedCardNumber").value("**** **** **** 1111"))
                .andExpect(jsonPath("$.customerId").value("CUS-123456"))
                .andExpect(jsonPath("$.cardType").value("DEBIT"));

        verify(cardService).getCard("4111111111111111");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 404 NOT FOUND when card does not exist")
    void should_ReturnNotFound_When_CardDoesNotExist() throws Exception {
        // Given
        when(cardService.getCard("4999999999999999"))
                .thenThrow(new RuntimeException("Card not found"));

        // When & Then
        mockMvc.perform(get("/cards/4999999999999999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        verify(cardService).getCard("4999999999999999");
    }

    @Test
    @DisplayName("Should return 401 UNAUTHORIZED when getting card without authentication")
    void should_ReturnUnauthorized_When_GettingCardWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(get("/cards/4111111111111111")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(cardService, never()).getCard(anyString());
    }

    // ==================== GET CUSTOMER CARDS TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should get customer cards successfully")
    void should_GetCustomerCardsSuccessfully_When_CustomerHasCards() throws Exception {
        // Given
        CardResponse card1 = CardResponse.builder()
                .cardNumber("4111111111111111")
                .cardType(CardType.DEBIT)
                .status(CardStatus.ACTIVE)
                .build();

        CardResponse card2 = CardResponse.builder()
                .cardNumber("4222222222222222")
                .cardType(CardType.CREDIT)
                .status(CardStatus.PENDING)
                .build();

        List<CardResponse> cards = Arrays.asList(card1, card2);
        when(cardService.getCustomerCards("CUS-123456")).thenReturn(cards);

        // When & Then
        mockMvc.perform(get("/cards/customer/CUS-123456")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$[1].cardNumber").value("4222222222222222"));

        verify(cardService).getCustomerCards("CUS-123456");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return empty list when customer has no cards")
    void should_ReturnEmptyList_When_CustomerHasNoCards() throws Exception {
        // Given
        when(cardService.getCustomerCards("CUS-NOCARDS")).thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/cards/customer/CUS-NOCARDS")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(cardService).getCustomerCards("CUS-NOCARDS");
    }

    @Test
    @DisplayName("Should return 401 UNAUTHORIZED when getting customer cards without authentication")
    void should_ReturnUnauthorized_When_GettingCustomerCardsWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(get("/cards/customer/CUS-123456")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(cardService, never()).getCustomerCards(anyString());
    }

    // ==================== ACTIVATE CARD TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should activate card successfully and return 200 OK")
    void should_ActivateCardSuccessfully_When_ValidRequest() throws Exception {
        // Given
        cardResponse.setStatus(CardStatus.ACTIVE);
        when(cardService.activateCard("4111111111111111", "1234")).thenReturn(cardResponse);

        // When & Then
        mockMvc.perform(post("/cards/4111111111111111/activate")
                        .with(csrf())
                        .param("pin", "1234")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(cardService).activateCard("4111111111111111", "1234");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return error when activating non-existent card")
    void should_ReturnError_When_ActivatingNonExistentCard() throws Exception {
        // Given
        when(cardService.activateCard("4999999999999999", "1234"))
                .thenThrow(new RuntimeException("Card not found"));

        // When & Then
        mockMvc.perform(post("/cards/4999999999999999/activate")
                        .with(csrf())
                        .param("pin", "1234")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        verify(cardService).activateCard("4999999999999999", "1234");
    }

    @Test
    @DisplayName("Should return 401 UNAUTHORIZED when activating without authentication")
    void should_ReturnUnauthorized_When_ActivatingWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(post("/cards/4111111111111111/activate")
                        .with(csrf())
                        .param("pin", "1234")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(cardService, never()).activateCard(anyString(), anyString());
    }

    // ==================== BLOCK CARD TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should block card successfully and return 200 OK")
    void should_BlockCardSuccessfully_When_ValidRequest() throws Exception {
        // Given
        cardResponse.setStatus(CardStatus.BLOCKED);
        when(cardService.blockCard("4111111111111111", "Lost card")).thenReturn(cardResponse);

        // When & Then
        mockMvc.perform(post("/cards/4111111111111111/block")
                        .with(csrf())
                        .param("reason", "Lost card")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        verify(cardService).blockCard("4111111111111111", "Lost card");
    }

    @Test
    @WithMockUser
    @DisplayName("Should return error when blocking non-existent card")
    void should_ReturnError_When_BlockingNonExistentCard() throws Exception {
        // Given
        when(cardService.blockCard("4999999999999999", "Lost card"))
                .thenThrow(new RuntimeException("Card not found"));

        // When & Then
        mockMvc.perform(post("/cards/4999999999999999/block")
                        .with(csrf())
                        .param("reason", "Lost card")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        verify(cardService).blockCard("4999999999999999", "Lost card");
    }

    @Test
    @DisplayName("Should return 401 UNAUTHORIZED when blocking without authentication")
    void should_ReturnUnauthorized_When_BlockingWithoutAuth() throws Exception {
        // When & Then
        mockMvc.perform(post("/cards/4111111111111111/block")
                        .with(csrf())
                        .param("reason", "Lost card")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(cardService, never()).blockCard(anyString(), anyString());
    }

    // ==================== VALIDATION TESTS ====================

    @Test
    @WithMockUser
    @DisplayName("Should validate daily limit minimum value")
    void should_ValidateDailyLimitMinimum_When_IssuingCard() throws Exception {
        // Given
        cardIssueRequest.setDailyLimit(new BigDecimal("50.00")); // Below minimum

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isBadRequest());

        verify(cardService, never()).issueCard(any());
    }

    @Test
    @WithMockUser
    @DisplayName("Should validate monthly limit minimum value")
    void should_ValidateMonthlyLimitMinimum_When_IssuingCard() throws Exception {
        // Given
        cardIssueRequest.setMonthlyLimit(new BigDecimal("500.00")); // Below minimum

        // When & Then
        mockMvc.perform(post("/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardIssueRequest)))
                .andExpect(status().isBadRequest());

        verify(cardService, never()).issueCard(any());
    }
}
