package com.banking.card.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Card Entity Tests")
class CardTest {

    private Card card;

    @BeforeEach
    void setUp() {
        card = Card.builder()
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
                .build();
    }

    // ==================== ACTIVATE METHOD TESTS ====================

    @Test
    @DisplayName("Should activate card and set status to ACTIVE")
    void should_SetStatusToActive_When_ActivatingCard() {
        // Given
        card.setStatus(CardStatus.PENDING);

        // When
        card.activate();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should activate card from any status")
    void should_ActivateCard_From_AnyStatus() {
        // Given
        card.setStatus(CardStatus.BLOCKED);

        // When
        card.activate();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    // ==================== BLOCK METHOD TESTS ====================

    @Test
    @DisplayName("Should block card and set status to BLOCKED")
    void should_SetStatusToBlocked_When_BlockingCard() {
        // Given
        card.setStatus(CardStatus.ACTIVE);

        // When
        card.block("Lost card");

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should set blocked reason when blocking card")
    void should_SetBlockedReason_When_BlockingCard() {
        // Given
        String reason = "Suspected fraud";

        // When
        card.block(reason);

        // Then
        assertThat(card.getBlockedReason()).isEqualTo(reason);
    }

    @Test
    @DisplayName("Should set blockedAt timestamp when blocking card")
    void should_SetBlockedAtTimestamp_When_BlockingCard() {
        // Given
        LocalDateTime beforeBlock = LocalDateTime.now();

        // When
        card.block("Stolen card");

        // Then
        assertThat(card.getBlockedAt()).isNotNull();
        assertThat(card.getBlockedAt()).isAfterOrEqualTo(beforeBlock);
        assertThat(card.getBlockedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should set all block fields when blocking card")
    void should_SetAllBlockFields_When_BlockingCard() {
        // Given
        String reason = "Customer request";

        // When
        card.block(reason);

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.BLOCKED);
        assertThat(card.getBlockedReason()).isEqualTo(reason);
        assertThat(card.getBlockedAt()).isNotNull();
    }

    // ==================== CANCEL METHOD TESTS ====================

    @Test
    @DisplayName("Should cancel card and set status to CANCELLED")
    void should_SetStatusToCancelled_When_CancellingCard() {
        // Given
        card.setStatus(CardStatus.ACTIVE);

        // When
        card.cancel();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.CANCELLED);
    }

    @Test
    @DisplayName("Should cancel card from PENDING status")
    void should_CancelCard_When_StatusIsPending() {
        // Given
        card.setStatus(CardStatus.PENDING);

        // When
        card.cancel();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.CANCELLED);
    }

    @Test
    @DisplayName("Should cancel card from BLOCKED status")
    void should_CancelCard_When_StatusIsBlocked() {
        // Given
        card.setStatus(CardStatus.BLOCKED);

        // When
        card.cancel();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.CANCELLED);
    }

    // ==================== IS EXPIRED TESTS ====================

    @Test
    @DisplayName("Should return true when card is expired")
    void should_ReturnTrue_When_CardIsExpired() {
        // Given
        card.setExpiryDate(LocalDate.now().minusDays(1));

        // When
        boolean isExpired = card.isExpired();

        // Then
        assertThat(isExpired).isTrue();
    }

    @Test
    @DisplayName("Should return false when card is not expired")
    void should_ReturnFalse_When_CardIsNotExpired() {
        // Given
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isExpired = card.isExpired();

        // Then
        assertThat(isExpired).isFalse();
    }

    @Test
    @DisplayName("Should return true when expiry date is in the past")
    void should_ReturnTrue_When_ExpiryDateIsInPast() {
        // Given
        card.setExpiryDate(LocalDate.now().minusYears(1));

        // When
        boolean isExpired = card.isExpired();

        // Then
        assertThat(isExpired).isTrue();
    }

    @Test
    @DisplayName("Should return false when expiry date is today")
    void should_ReturnFalse_When_ExpiryDateIsToday() {
        // Given
        card.setExpiryDate(LocalDate.now());

        // When
        boolean isExpired = card.isExpired();

        // Then
        assertThat(isExpired).isFalse();
    }

    // ==================== IS ACTIVE TESTS ====================

    @Test
    @DisplayName("Should return true when card is ACTIVE and not expired")
    void should_ReturnTrue_When_CardIsActiveAndNotExpired() {
        // Given
        card.setStatus(CardStatus.ACTIVE);
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isTrue();
    }

    @Test
    @DisplayName("Should return false when card is expired even if status is ACTIVE")
    void should_ReturnFalse_When_CardIsExpiredEvenIfActive() {
        // Given
        card.setStatus(CardStatus.ACTIVE);
        card.setExpiryDate(LocalDate.now().minusDays(1));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    @Test
    @DisplayName("Should return false when card status is not ACTIVE")
    void should_ReturnFalse_When_CardStatusIsNotActive() {
        // Given
        card.setStatus(CardStatus.PENDING);
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    @Test
    @DisplayName("Should return false when card is BLOCKED")
    void should_ReturnFalse_When_CardIsBlocked() {
        // Given
        card.setStatus(CardStatus.BLOCKED);
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    @Test
    @DisplayName("Should return false when card is CANCELLED")
    void should_ReturnFalse_When_CardIsCancelled() {
        // Given
        card.setStatus(CardStatus.CANCELLED);
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    @Test
    @DisplayName("Should return false when card is PENDING")
    void should_ReturnFalse_When_CardIsPending() {
        // Given
        card.setStatus(CardStatus.PENDING);
        card.setExpiryDate(LocalDate.now().plusYears(2));

        // When
        boolean isActive = card.isActive();

        // Then
        assertThat(isActive).isFalse();
    }

    // ==================== BUILDER PATTERN TESTS ====================

    @Test
    @DisplayName("Should build card with all fields using builder")
    void should_BuildCardWithAllFields_When_UsingBuilder() {
        // When
        Card builtCard = Card.builder()
                .cardNumber("4222222222222222")
                .customerId("CUS-789")
                .accountNumber("TR330006100519786457841326")
                .cardType(CardType.CREDIT)
                .cardholderName("Jane Smith")
                .cvv("456")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.ACTIVE)
                .dailyLimit(new BigDecimal("10000.00"))
                .monthlyLimit(new BigDecimal("100000.00"))
                .transactionLimit(new BigDecimal("10000.00"))
                .creditLimit(new BigDecimal("50000.00"))
                .availableCredit(new BigDecimal("50000.00"))
                .dailySpent(new BigDecimal("1000.00"))
                .monthlySpent(new BigDecimal("5000.00"))
                .isContactlessEnabled(false)
                .isOnlineEnabled(true)
                .isInternationalEnabled(true)
                .build();

        // Then
        assertThat(builtCard.getCardNumber()).isEqualTo("4222222222222222");
        assertThat(builtCard.getCustomerId()).isEqualTo("CUS-789");
        assertThat(builtCard.getCardType()).isEqualTo(CardType.CREDIT);
        assertThat(builtCard.getCardholderName()).isEqualTo("Jane Smith");
        assertThat(builtCard.getCvv()).isEqualTo("456");
        assertThat(builtCard.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(builtCard.getDailyLimit()).isEqualByComparingTo(new BigDecimal("10000.00"));
        assertThat(builtCard.getCreditLimit()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(builtCard.getIsContactlessEnabled()).isFalse();
        assertThat(builtCard.getIsOnlineEnabled()).isTrue();
        assertThat(builtCard.getIsInternationalEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should set default values for spent amounts")
    void should_SetDefaultValues_When_BuildingCard() {
        // When
        Card newCard = Card.builder()
                .cardNumber("4333333333333333")
                .customerId("CUS-999")
                .build();

        // Then
        assertThat(newCard.getDailySpent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newCard.getMonthlySpent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newCard.getIsContactlessEnabled()).isTrue();
        assertThat(newCard.getIsOnlineEnabled()).isTrue();
        assertThat(newCard.getIsInternationalEnabled()).isFalse();
    }

    // ==================== SERIALIZABLE TESTS ====================

    @Test
    @DisplayName("Should be serializable")
    void should_BeSerializable() {
        // Then
        assertThat(card).isInstanceOf(java.io.Serializable.class);
    }

    // ==================== BIGDECIMAL PRECISION TESTS ====================

    @Test
    @DisplayName("Should maintain BigDecimal precision for daily limit")
    void should_MaintainBigDecimalPrecision_When_SettingDailyLimit() {
        // Given
        BigDecimal limit = new BigDecimal("5999.99");

        // When
        card.setDailyLimit(limit);

        // Then
        assertThat(card.getDailyLimit()).isEqualByComparingTo(limit);
        assertThat(card.getDailyLimit().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should maintain BigDecimal precision for credit limit")
    void should_MaintainBigDecimalPrecision_When_SettingCreditLimit() {
        // Given
        BigDecimal limit = new BigDecimal("25000.50");

        // When
        card.setCreditLimit(limit);

        // Then
        assertThat(card.getCreditLimit()).isEqualByComparingTo(limit);
        assertThat(card.getCreditLimit().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should handle zero BigDecimal values correctly")
    void should_HandleZeroBigDecimalValues_When_SettingSpent() {
        // Given
        card.setDailySpent(BigDecimal.ZERO);
        card.setMonthlySpent(BigDecimal.ZERO);

        // Then
        assertThat(card.getDailySpent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(card.getMonthlySpent()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ==================== STATE TRANSITION TESTS ====================

    @Test
    @DisplayName("Should transition from PENDING to ACTIVE")
    void should_TransitionFromPendingToActive() {
        // Given
        card.setStatus(CardStatus.PENDING);

        // When
        card.activate();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should transition from ACTIVE to BLOCKED")
    void should_TransitionFromActiveToBlocked() {
        // Given
        card.setStatus(CardStatus.ACTIVE);

        // When
        card.block("Suspicious activity");

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should transition from BLOCKED to ACTIVE")
    void should_TransitionFromBlockedToActive() {
        // Given
        card.setStatus(CardStatus.BLOCKED);

        // When
        card.activate();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should transition from ACTIVE to CANCELLED")
    void should_TransitionFromActiveToCancelled() {
        // Given
        card.setStatus(CardStatus.ACTIVE);

        // When
        card.cancel();

        // Then
        assertThat(card.getStatus()).isEqualTo(CardStatus.CANCELLED);
    }
}
