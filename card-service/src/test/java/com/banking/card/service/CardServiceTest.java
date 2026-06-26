package com.banking.card.service;

import com.banking.card.dto.CardIssueRequest;
import com.banking.card.dto.CardResponse;
import com.banking.card.model.Card;
import com.banking.card.model.CardStatus;
import com.banking.card.model.CardType;
import com.banking.card.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Card Service Tests")
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardService cardService;

    private CardIssueRequest cardIssueRequest;
    private Card sampleCard;

    @BeforeEach
    void setUp() {
        cardIssueRequest = new CardIssueRequest();
        cardIssueRequest.setCustomerId("CUS-123456");
        cardIssueRequest.setAccountNumber("TR330006100519786457841326");
        cardIssueRequest.setCardType(CardType.DEBIT);
        cardIssueRequest.setCardholderName("John Doe");
        cardIssueRequest.setDailyLimit(new BigDecimal("5000.00"));
        cardIssueRequest.setMonthlyLimit(new BigDecimal("50000.00"));

        sampleCard = Card.builder()
                .id(1L)
                .cardNumber("4111111111111111")
                .customerId("CUS-123456")
                .accountNumber("TR330006100519786457841326")
                .cardType(CardType.DEBIT)
                .cardholderName("John Doe")
                .cvv("123")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.PENDING)
                .dailyLimit(new BigDecimal("5000.00"))
                .monthlyLimit(new BigDecimal("50000.00"))
                .transactionLimit(new BigDecimal("5000.00"))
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
    @DisplayName("Should issue DEBIT card successfully")
    void should_IssueCardSuccessfully_When_ValidDebitCardRequest() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        CardResponse response = cardService.issueCard(cardIssueRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getCardNumber()).isNotNull();
        assertThat(response.getMaskedCardNumber()).matches("\\*\\*\\*\\* \\*\\*\\*\\* \\*\\*\\*\\* \\d{4}");
        assertThat(response.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(response.getCardType()).isEqualTo(CardType.DEBIT);
        assertThat(response.getStatus()).isEqualTo(CardStatus.PENDING);
        assertThat(response.getDailyLimit()).isEqualByComparingTo(new BigDecimal("5000.00"));
        assertThat(response.getMonthlyLimit()).isEqualByComparingTo(new BigDecimal("50000.00"));

        verify(cardRepository).save(any(Card.class));
    }

    @Test
    @DisplayName("Should issue CREDIT card successfully")
    void should_IssueCardSuccessfully_When_ValidCreditCardRequest() {
        // Given
        cardIssueRequest.setCardType(CardType.CREDIT);
        cardIssueRequest.setCreditLimit(new BigDecimal("20000.00"));

        Card creditCard = Card.builder()
                .cardNumber("4222222222222222")
                .cardType(CardType.CREDIT)
                .creditLimit(new BigDecimal("20000.00"))
                .availableCredit(new BigDecimal("20000.00"))
                .status(CardStatus.PENDING)
                .build();

        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(creditCard);

        // When
        CardResponse response = cardService.issueCard(cardIssueRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getCardType()).isEqualTo(CardType.CREDIT);

        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());
        assertThat(cardCaptor.getValue().getCreditLimit()).isEqualByComparingTo(new BigDecimal("20000.00"));
        assertThat(cardCaptor.getValue().getAvailableCredit()).isEqualByComparingTo(new BigDecimal("20000.00"));
    }

    @Test
    @DisplayName("Should issue PREPAID card successfully")
    void should_IssueCardSuccessfully_When_ValidPrepaidCardRequest() {
        // Given
        cardIssueRequest.setCardType(CardType.PREPAID);

        Card prepaidCard = Card.builder()
                .cardNumber("4333333333333333")
                .cardType(CardType.PREPAID)
                .status(CardStatus.PENDING)
                .build();

        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(prepaidCard);

        // When
        CardResponse response = cardService.issueCard(cardIssueRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getCardType()).isEqualTo(CardType.PREPAID);
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    @DisplayName("Should generate unique card number starting with 4")
    void should_GenerateUniqueCardNumber_When_IssuingCard() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        String cardNumber = cardCaptor.getValue().getCardNumber();
        assertThat(cardNumber).startsWith("4"); // Visa
        assertThat(cardNumber).hasSize(16);
        assertThat(cardNumber).matches("\\d{16}");
    }

    @Test
    @DisplayName("Should retry card number generation if duplicate exists")
    void should_RetryCardNumberGeneration_When_DuplicateExists() {
        // Given
        when(cardRepository.existsByCardNumber(anyString()))
                .thenReturn(true)  // First attempt - duplicate
                .thenReturn(false); // Second attempt - unique
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        verify(cardRepository, atLeast(2)).existsByCardNumber(anyString());
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    @DisplayName("Should generate valid CVV with 3 digits")
    void should_GenerateValidCVV_When_IssuingCard() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        String cvv = cardCaptor.getValue().getCvv();
        assertThat(cvv).hasSize(3);
        assertThat(cvv).matches("\\d{3}");
        assertThat(Integer.parseInt(cvv)).isBetween(0, 999);
    }

    @Test
    @DisplayName("Should set expiry date to 3 years from now")
    void should_SetExpiryDateTo3Years_When_IssuingCard() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        LocalDate expiryDate = cardCaptor.getValue().getExpiryDate();
        LocalDate expectedDate = LocalDate.now().plusYears(3);
        assertThat(expiryDate).isEqualTo(expectedDate);
    }

    @Test
    @DisplayName("Should set initial status to PENDING")
    void should_SetStatusToPending_When_IssuingCard() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());
        assertThat(cardCaptor.getValue().getStatus()).isEqualTo(CardStatus.PENDING);
    }

    @Test
    @DisplayName("Should initialize spent amounts to zero")
    void should_InitializeSpentAmountsToZero_When_IssuingCard() {
        // Given
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        Card savedCard = cardCaptor.getValue();
        assertThat(savedCard.getDailySpent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(savedCard.getMonthlySpent()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ==================== GET CARD TESTS ====================

    @Test
    @DisplayName("Should get card successfully by card number")
    void should_GetCardSuccessfully_When_CardExists() {
        // Given
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));

        // When
        CardResponse response = cardService.getCard("4111111111111111");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getCardNumber()).isEqualTo("4111111111111111");
        assertThat(response.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(response.getCardType()).isEqualTo(CardType.DEBIT);

        verify(cardRepository).findByCardNumber("4111111111111111");
    }

    @Test
    @DisplayName("Should throw exception when card not found")
    void should_ThrowException_When_CardNotFound() {
        // Given
        when(cardRepository.findByCardNumber("4999999999999999")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> cardService.getCard("4999999999999999"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findByCardNumber("4999999999999999");
    }

    // ==================== GET CUSTOMER CARDS TESTS ====================

    @Test
    @DisplayName("Should get all customer cards successfully")
    void should_GetAllCustomerCards_When_CustomerHasMultipleCards() {
        // Given
        Card card1 = Card.builder()
                .cardNumber("4111111111111111")
                .customerId("CUS-123456")
                .cardType(CardType.DEBIT)
                .status(CardStatus.ACTIVE)
                .build();

        Card card2 = Card.builder()
                .cardNumber("4222222222222222")
                .customerId("CUS-123456")
                .cardType(CardType.CREDIT)
                .status(CardStatus.PENDING)
                .build();

        when(cardRepository.findByCustomerId("CUS-123456")).thenReturn(Arrays.asList(card1, card2));

        // When
        List<CardResponse> responses = cardService.getCustomerCards("CUS-123456");

        // Then
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getCardNumber()).isEqualTo("4111111111111111");
        assertThat(responses.get(1).getCardNumber()).isEqualTo("4222222222222222");

        verify(cardRepository).findByCustomerId("CUS-123456");
    }

    @Test
    @DisplayName("Should return empty list when customer has no cards")
    void should_ReturnEmptyList_When_CustomerHasNoCards() {
        // Given
        when(cardRepository.findByCustomerId("CUS-NOCARDS")).thenReturn(Collections.emptyList());

        // When
        List<CardResponse> responses = cardService.getCustomerCards("CUS-NOCARDS");

        // Then
        assertThat(responses).isEmpty();
        verify(cardRepository).findByCustomerId("CUS-NOCARDS");
    }

    @Test
    @DisplayName("Should get single card when customer has only one")
    void should_GetSingleCard_When_CustomerHasOneCard() {
        // Given
        when(cardRepository.findByCustomerId("CUS-123456")).thenReturn(Collections.singletonList(sampleCard));

        // When
        List<CardResponse> responses = cardService.getCustomerCards("CUS-123456");

        // Then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getCardNumber()).isEqualTo("4111111111111111");
        verify(cardRepository).findByCustomerId("CUS-123456");
    }

    // ==================== ACTIVATE CARD TESTS ====================

    @Test
    @DisplayName("Should activate card successfully from PENDING status")
    void should_ActivateCardSuccessfully_When_CardStatusIsPending() {
        // Given
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        CardResponse response = cardService.activateCard("4111111111111111", "1234");

        // Then
        assertThat(response).isNotNull();

        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        Card activatedCard = cardCaptor.getValue();
        assertThat(activatedCard.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(activatedCard.getPinHash()).isNotNull();
        assertThat(activatedCard.getPinHash()).startsWith("hashed_");
    }

    @Test
    @DisplayName("Should hash PIN when activating card")
    void should_HashPin_When_ActivatingCard() {
        // Given
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.activateCard("4111111111111111", "5678");

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        String pinHash = cardCaptor.getValue().getPinHash();
        assertThat(pinHash).isEqualTo("hashed_5678"); // Simplified hash for testing
    }

    @Test
    @DisplayName("Should throw exception when activating non-existent card")
    void should_ThrowException_When_ActivatingNonExistentCard() {
        // Given
        when(cardRepository.findByCardNumber("4999999999999999")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> cardService.activateCard("4999999999999999", "1234"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findByCardNumber("4999999999999999");
        verify(cardRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when card status is not PENDING")
    void should_ThrowException_When_CardStatusIsNotPending() {
        // Given
        sampleCard.setStatus(CardStatus.ACTIVE);
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));

        // When & Then
        assertThatThrownBy(() -> cardService.activateCard("4111111111111111", "1234"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Card cannot be activated");

        verify(cardRepository).findByCardNumber("4111111111111111");
        verify(cardRepository, never()).save(any());
    }

    // ==================== BLOCK CARD TESTS ====================

    @Test
    @DisplayName("Should block card successfully with reason")
    void should_BlockCardSuccessfully_When_CardExists() {
        // Given
        sampleCard.setStatus(CardStatus.ACTIVE);
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        CardResponse response = cardService.blockCard("4111111111111111", "Lost card");

        // Then
        assertThat(response).isNotNull();

        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        Card blockedCard = cardCaptor.getValue();
        assertThat(blockedCard.getStatus()).isEqualTo(CardStatus.BLOCKED);
        assertThat(blockedCard.getBlockedReason()).isEqualTo("Lost card");
        assertThat(blockedCard.getBlockedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should set blockedAt timestamp when blocking card")
    void should_SetBlockedAtTimestamp_When_BlockingCard() {
        // Given
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        LocalDateTime beforeBlock = LocalDateTime.now();

        // When
        cardService.blockCard("4111111111111111", "Suspected fraud");

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        LocalDateTime blockedAt = cardCaptor.getValue().getBlockedAt();
        assertThat(blockedAt).isNotNull();
        assertThat(blockedAt).isAfterOrEqualTo(beforeBlock);
        assertThat(blockedAt).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should throw exception when blocking non-existent card")
    void should_ThrowException_When_BlockingNonExistentCard() {
        // Given
        when(cardRepository.findByCardNumber("4999999999999999")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> cardService.blockCard("4999999999999999", "Lost card"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findByCardNumber("4999999999999999");
        verify(cardRepository, never()).save(any());
    }

    // ==================== HELPER METHOD TESTS ====================

    @Test
    @DisplayName("Should mask card number correctly")
    void should_MaskCardNumber_When_CardNumberIsValid() {
        // Given
        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));

        // When
        CardResponse response = cardService.getCard("4111111111111111");

        // Then
        assertThat(response.getMaskedCardNumber()).isEqualTo("**** **** **** 1111");
    }

    @Test
    @DisplayName("Should map all fields to response correctly")
    void should_MapAllFields_When_ConvertingToResponse() {
        // Given
        sampleCard.setIsContactlessEnabled(true);
        sampleCard.setIsOnlineEnabled(true);
        sampleCard.setIsInternationalEnabled(false);
        sampleCard.setDailySpent(new BigDecimal("1000.00"));
        sampleCard.setMonthlySpent(new BigDecimal("5000.00"));

        when(cardRepository.findByCardNumber("4111111111111111")).thenReturn(Optional.of(sampleCard));

        // When
        CardResponse response = cardService.getCard("4111111111111111");

        // Then
        assertThat(response.getCardNumber()).isEqualTo(sampleCard.getCardNumber());
        assertThat(response.getCustomerId()).isEqualTo(sampleCard.getCustomerId());
        assertThat(response.getAccountNumber()).isEqualTo(sampleCard.getAccountNumber());
        assertThat(response.getCardType()).isEqualTo(sampleCard.getCardType());
        assertThat(response.getCardholderName()).isEqualTo(sampleCard.getCardholderName());
        assertThat(response.getExpiryDate()).isEqualTo(sampleCard.getExpiryDate());
        assertThat(response.getStatus()).isEqualTo(sampleCard.getStatus());
        assertThat(response.getDailyLimit()).isEqualByComparingTo(sampleCard.getDailyLimit());
        assertThat(response.getMonthlyLimit()).isEqualByComparingTo(sampleCard.getMonthlyLimit());
        assertThat(response.getDailySpent()).isEqualByComparingTo(sampleCard.getDailySpent());
        assertThat(response.getMonthlySpent()).isEqualByComparingTo(sampleCard.getMonthlySpent());
        assertThat(response.getIsContactlessEnabled()).isEqualTo(sampleCard.getIsContactlessEnabled());
        assertThat(response.getIsOnlineEnabled()).isEqualTo(sampleCard.getIsOnlineEnabled());
        assertThat(response.getIsInternationalEnabled()).isEqualTo(sampleCard.getIsInternationalEnabled());
    }

    // ==================== BIGDECIMAL HANDLING TESTS ====================

    @Test
    @DisplayName("Should handle BigDecimal precision for daily limit")
    void should_HandleBigDecimalPrecision_When_SettingDailyLimit() {
        // Given
        cardIssueRequest.setDailyLimit(new BigDecimal("9999.99"));
        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        BigDecimal dailyLimit = cardCaptor.getValue().getDailyLimit();
        assertThat(dailyLimit).isEqualByComparingTo(new BigDecimal("9999.99"));
    }

    @Test
    @DisplayName("Should handle BigDecimal precision for credit limit")
    void should_HandleBigDecimalPrecision_When_SettingCreditLimit() {
        // Given
        cardIssueRequest.setCardType(CardType.CREDIT);
        cardIssueRequest.setCreditLimit(new BigDecimal("25000.50"));

        when(cardRepository.existsByCardNumber(anyString())).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(sampleCard);

        // When
        cardService.issueCard(cardIssueRequest);

        // Then
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        BigDecimal creditLimit = cardCaptor.getValue().getCreditLimit();
        assertThat(creditLimit).isEqualByComparingTo(new BigDecimal("25000.50"));
        assertThat(creditLimit).isEqualByComparingTo(cardCaptor.getValue().getAvailableCredit());
    }
}
