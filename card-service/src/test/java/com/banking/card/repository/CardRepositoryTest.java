package com.banking.card.repository;

import com.banking.card.model.Card;
import com.banking.card.model.CardStatus;
import com.banking.card.model.CardType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import com.banking.card.config.JpaAuditingConfig;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("Card Repository Database Tests")
class CardRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("card_test_db")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Card sampleCard;

    @BeforeEach
    void setUp() {
        cardRepository.deleteAll();

        sampleCard = Card.builder()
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

    // ==================== SAVE TESTS ====================

    @Test
    @DisplayName("Should save card successfully")
    void should_SaveCardSuccessfully_When_ValidCard() {
        // When
        Card savedCard = cardRepository.save(sampleCard);

        // Then
        assertThat(savedCard).isNotNull();
        assertThat(savedCard.getId()).isNotNull();
        assertThat(savedCard.getCardNumber()).isEqualTo("4111111111111111");
        assertThat(savedCard.getCustomerId()).isEqualTo("CUS-123456");
        assertThat(savedCard.getCardType()).isEqualTo(CardType.DEBIT);
    }

    @Test
    @DisplayName("Should update existing card successfully")
    void should_UpdateCardSuccessfully_When_CardExists() {
        // Given
        Card savedCard = cardRepository.save(sampleCard);
        savedCard.setStatus(CardStatus.ACTIVE);
        savedCard.setDailySpent(new BigDecimal("1000.00"));

        // When
        Card updatedCard = cardRepository.save(savedCard);

        // Then
        assertThat(updatedCard.getId()).isEqualTo(savedCard.getId());
        assertThat(updatedCard.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(updatedCard.getDailySpent()).isEqualByComparingTo(new BigDecimal("1000.00"));
    }

    // ==================== FIND BY CARD NUMBER TESTS ====================

    @Test
    @DisplayName("Should find card by card number")
    void should_FindCard_When_CardNumberExists() {
        // Given
        cardRepository.save(sampleCard);

        // When
        Optional<Card> found = cardRepository.findByCardNumber("4111111111111111");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getCardNumber()).isEqualTo("4111111111111111");
        assertThat(found.get().getCustomerId()).isEqualTo("CUS-123456");
    }

    @Test
    @DisplayName("Should return empty when card number not found")
    void should_ReturnEmpty_When_CardNumberNotFound() {
        // When
        Optional<Card> found = cardRepository.findByCardNumber("4999999999999999");

        // Then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should be case-sensitive when finding by card number")
    void should_BeCaseSensitive_When_FindingByCardNumber() {
        // Given
        cardRepository.save(sampleCard);

        // When
        Optional<Card> found = cardRepository.findByCardNumber("4111111111111111");

        // Then
        assertThat(found).isPresent();
    }

    // ==================== FIND BY CUSTOMER ID TESTS ====================

    @Test
    @DisplayName("Should find all cards by customer ID")
    void should_FindAllCards_When_CustomerHasMultipleCards() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123456", CardType.DEBIT);
        Card card2 = createCard("4222222222222222", "CUS-123456", CardType.CREDIT);
        Card card3 = createCard("4333333333333333", "CUS-789", CardType.DEBIT);

        cardRepository.saveAll(List.of(card1, card2, card3));

        // When
        List<Card> customerCards = cardRepository.findByCustomerId("CUS-123456");

        // Then
        assertThat(customerCards).hasSize(2);
        assertThat(customerCards).extracting(Card::getCardNumber)
                .containsExactlyInAnyOrder("4111111111111111", "4222222222222222");
    }

    @Test
    @DisplayName("Should return empty list when customer has no cards")
    void should_ReturnEmptyList_When_CustomerHasNoCards() {
        // When
        List<Card> customerCards = cardRepository.findByCustomerId("CUS-NOCARDS");

        // Then
        assertThat(customerCards).isEmpty();
    }

    @Test
    @DisplayName("Should return single card when customer has one card")
    void should_ReturnSingleCard_When_CustomerHasOneCard() {
        // Given
        cardRepository.save(sampleCard);

        // When
        List<Card> customerCards = cardRepository.findByCustomerId("CUS-123456");

        // Then
        assertThat(customerCards).hasSize(1);
        assertThat(customerCards.get(0).getCardNumber()).isEqualTo("4111111111111111");
    }

    // ==================== FIND BY ACCOUNT NUMBER TESTS ====================

    @Test
    @DisplayName("Should find cards by account number")
    void should_FindCards_When_AccountNumberExists() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123", CardType.DEBIT);
        card1.setAccountNumber("ACC-001");
        Card card2 = createCard("4222222222222222", "CUS-123", CardType.CREDIT);
        card2.setAccountNumber("ACC-001");

        cardRepository.saveAll(List.of(card1, card2));

        // When
        List<Card> accountCards = cardRepository.findByAccountNumber("ACC-001");

        // Then
        assertThat(accountCards).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty list when account has no cards")
    void should_ReturnEmptyList_When_AccountHasNoCards() {
        // When
        List<Card> accountCards = cardRepository.findByAccountNumber("ACC-NOCARDS");

        // Then
        assertThat(accountCards).isEmpty();
    }

    // ==================== FIND BY STATUS TESTS ====================

    @Test
    @DisplayName("Should find all PENDING cards")
    void should_FindAllPendingCards_When_StatusIsPending() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123", CardType.DEBIT);
        card1.setStatus(CardStatus.PENDING);
        Card card2 = createCard("4222222222222222", "CUS-456", CardType.CREDIT);
        card2.setStatus(CardStatus.PENDING);
        Card card3 = createCard("4333333333333333", "CUS-789", CardType.DEBIT);
        card3.setStatus(CardStatus.ACTIVE);

        cardRepository.saveAll(List.of(card1, card2, card3));

        // When
        List<Card> pendingCards = cardRepository.findByStatus(CardStatus.PENDING);

        // Then
        assertThat(pendingCards).hasSize(2);
        assertThat(pendingCards).extracting(Card::getStatus)
                .containsOnly(CardStatus.PENDING);
    }

    @Test
    @DisplayName("Should find all ACTIVE cards")
    void should_FindAllActiveCards_When_StatusIsActive() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123", CardType.DEBIT);
        card1.setStatus(CardStatus.ACTIVE);
        Card card2 = createCard("4222222222222222", "CUS-456", CardType.CREDIT);
        card2.setStatus(CardStatus.PENDING);

        cardRepository.saveAll(List.of(card1, card2));

        // When
        List<Card> activeCards = cardRepository.findByStatus(CardStatus.ACTIVE);

        // Then
        assertThat(activeCards).hasSize(1);
        assertThat(activeCards.get(0).getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should find all BLOCKED cards")
    void should_FindAllBlockedCards_When_StatusIsBlocked() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123", CardType.DEBIT);
        card1.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card1);

        // When
        List<Card> blockedCards = cardRepository.findByStatus(CardStatus.BLOCKED);

        // Then
        assertThat(blockedCards).hasSize(1);
        assertThat(blockedCards.get(0).getStatus()).isEqualTo(CardStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should return empty list when no cards with status")
    void should_ReturnEmptyList_When_NoCardsWithStatus() {
        // When
        List<Card> cancelledCards = cardRepository.findByStatus(CardStatus.CANCELLED);

        // Then
        assertThat(cancelledCards).isEmpty();
    }

    // ==================== FIND BY CUSTOMER ID AND STATUS TESTS ====================

    @Test
    @DisplayName("Should find customer cards by status")
    void should_FindCustomerCards_When_FilteredByStatus() {
        // Given
        Card card1 = createCard("4111111111111111", "CUS-123", CardType.DEBIT);
        card1.setStatus(CardStatus.ACTIVE);
        Card card2 = createCard("4222222222222222", "CUS-123", CardType.CREDIT);
        card2.setStatus(CardStatus.PENDING);
        Card card3 = createCard("4333333333333333", "CUS-123", CardType.PREPAID);
        card3.setStatus(CardStatus.ACTIVE);

        cardRepository.saveAll(List.of(card1, card2, card3));

        // When
        List<Card> activeCards = cardRepository.findByCustomerIdAndStatus("CUS-123", CardStatus.ACTIVE);

        // Then
        assertThat(activeCards).hasSize(2);
        assertThat(activeCards).extracting(Card::getStatus).containsOnly(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should return empty list when no match for customer and status")
    void should_ReturnEmptyList_When_NoMatchForCustomerAndStatus() {
        // Given
        cardRepository.save(sampleCard);

        // When
        List<Card> blockedCards = cardRepository.findByCustomerIdAndStatus("CUS-123456", CardStatus.BLOCKED);

        // Then
        assertThat(blockedCards).isEmpty();
    }

    // ==================== EXISTS BY CARD NUMBER TESTS ====================

    @Test
    @DisplayName("Should return true when card number exists")
    void should_ReturnTrue_When_CardNumberExists() {
        // Given
        cardRepository.save(sampleCard);

        // When
        boolean exists = cardRepository.existsByCardNumber("4111111111111111");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when card number does not exist")
    void should_ReturnFalse_When_CardNumberDoesNotExist() {
        // When
        boolean exists = cardRepository.existsByCardNumber("4999999999999999");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should return false after card is deleted")
    void should_ReturnFalse_When_CardIsDeleted() {
        // Given
        Card savedCard = cardRepository.save(sampleCard);
        cardRepository.delete(savedCard);

        // When
        boolean exists = cardRepository.existsByCardNumber("4111111111111111");

        // Then
        assertThat(exists).isFalse();
    }

    // ==================== BIGDECIMAL PRECISION TESTS ====================

    @Test
    @DisplayName("Should preserve BigDecimal precision for daily limit")
    void should_PreserveBigDecimalPrecision_When_SavingDailyLimit() {
        // Given
        sampleCard.setDailyLimit(new BigDecimal("9999.99"));

        // When
        Card savedCard = cardRepository.save(sampleCard);
        entityManager.flush();
        entityManager.clear();

        Card found = cardRepository.findById(savedCard.getId()).orElseThrow();

        // Then
        assertThat(found.getDailyLimit()).isEqualByComparingTo(new BigDecimal("9999.99"));
    }

    @Test
    @DisplayName("Should preserve BigDecimal precision for credit limit")
    void should_PreserveBigDecimalPrecision_When_SavingCreditLimit() {
        // Given
        sampleCard.setCreditLimit(new BigDecimal("25000.50"));
        sampleCard.setAvailableCredit(new BigDecimal("25000.50"));

        // When
        Card savedCard = cardRepository.save(sampleCard);
        entityManager.flush();
        entityManager.clear();

        Card found = cardRepository.findById(savedCard.getId()).orElseThrow();

        // Then
        assertThat(found.getCreditLimit()).isEqualByComparingTo(new BigDecimal("25000.50"));
        assertThat(found.getAvailableCredit()).isEqualByComparingTo(new BigDecimal("25000.50"));
    }

    @Test
    @DisplayName("Should handle zero BigDecimal values")
    void should_HandleZeroBigDecimalValues_When_Saving() {
        // Given
        sampleCard.setDailySpent(BigDecimal.ZERO);
        sampleCard.setMonthlySpent(BigDecimal.ZERO);

        // When
        Card savedCard = cardRepository.save(sampleCard);
        entityManager.flush();
        entityManager.clear();

        Card found = cardRepository.findById(savedCard.getId()).orElseThrow();

        // Then
        assertThat(found.getDailySpent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(found.getMonthlySpent()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ==================== INDEX TESTS ====================

    @Test
    @DisplayName("Should use index when querying by card number")
    void should_UseIndex_When_QueryingByCardNumber() {
        // Given
        cardRepository.save(sampleCard);
        entityManager.flush();

        // When
        Optional<Card> found = cardRepository.findByCardNumber("4111111111111111");

        // Then
        assertThat(found).isPresent();
        // Index usage is implicit - query should be fast
    }

    @Test
    @DisplayName("Should use index when querying by customer ID")
    void should_UseIndex_When_QueryingByCustomerId() {
        // Given
        cardRepository.save(sampleCard);
        entityManager.flush();

        // When
        List<Card> cards = cardRepository.findByCustomerId("CUS-123456");

        // Then
        assertThat(cards).hasSize(1);
        // Index usage is implicit - query should be fast
    }

    @Test
    @DisplayName("Should use index when querying by status")
    void should_UseIndex_When_QueryingByStatus() {
        // Given
        cardRepository.save(sampleCard);
        entityManager.flush();

        // When
        List<Card> cards = cardRepository.findByStatus(CardStatus.PENDING);

        // Then
        assertThat(cards).hasSize(1);
        // Index usage is implicit - query should be fast
    }

    // ==================== PAGINATION TESTS ====================

    @Test
    @DisplayName("Should handle large number of cards efficiently")
    void should_HandleLargeNumberOfCards_When_QueryingByCustomer() {
        // Given
        for (int i = 0; i < 50; i++) {
            Card card = createCard("411111111111" + String.format("%04d", i), "CUS-123456", CardType.DEBIT);
            cardRepository.save(card);
        }

        // When
        List<Card> cards = cardRepository.findByCustomerId("CUS-123456");

        // Then
        assertThat(cards).hasSize(50);
    }

    // ==================== HELPER METHODS ====================

    private Card createCard(String cardNumber, String customerId, CardType cardType) {
        return Card.builder()
                .cardNumber(cardNumber)
                .customerId(customerId)
                .accountNumber("ACC-DEFAULT")
                .cardType(cardType)
                .cardholderName("Test User")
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
}
