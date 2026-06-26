package com.banking.fraud.repository;

import com.banking.fraud.model.FraudRule;
import com.banking.fraud.model.RuleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("FraudRuleRepository Database Tests")
class FraudRuleRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("fraud_rule_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private FraudRuleRepository fraudRuleRepository;

    private FraudRule velocityRule;
    private FraudRule amountRule;
    private FraudRule disabledRule;

    @BeforeEach
    void setUp() {
        fraudRuleRepository.deleteAll();

        velocityRule = FraudRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleName("Velocity Check")
                .description("Detects multiple transfers in short time")
                .ruleType(RuleType.VELOCITY)
                .enabled(true)
                .timeWindowMinutes(60)
                .maxCount(5)
                .riskPoints(30)
                .createdAt(LocalDateTime.now())
                .build();

        amountRule = FraudRule.builder()
                .ruleId("RULE-AMT-001")
                .ruleName("High Amount")
                .description("Detects high amount transfers")
                .ruleType(RuleType.AMOUNT)
                .enabled(true)
                .threshold(new BigDecimal("50000.00"))
                .riskPoints(25)
                .createdAt(LocalDateTime.now())
                .build();

        disabledRule = FraudRule.builder()
                .ruleId("RULE-DIS-001")
                .ruleName("Disabled Rule")
                .description("This rule is disabled")
                .ruleType(RuleType.PATTERN)
                .enabled(false)
                .riskPoints(20)
                .createdAt(LocalDateTime.now())
                .build();

        fraudRuleRepository.saveAll(Arrays.asList(velocityRule, amountRule, disabledRule));
    }

    @Test
    @DisplayName("Should save fraud rule successfully")
    void should_SaveFraudRule_When_ValidEntity() {
        // Arrange
        FraudRule newRule = FraudRule.builder()
                .ruleId("RULE-NEW-001")
                .ruleName("New Rule")
                .ruleType(RuleType.DAILY_LIMIT)
                .enabled(true)
                .threshold(new BigDecimal("100000.00"))
                .riskPoints(20)
                .createdAt(LocalDateTime.now())
                .build();

        // Act
        FraudRule saved = fraudRuleRepository.save(newRule);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getRuleId()).isEqualTo("RULE-NEW-001");
    }

    @Test
    @DisplayName("Should find fraud rule by ruleId")
    void should_FindFraudRule_When_RuleIdProvided() {
        // Act
        Optional<FraudRule> found = fraudRuleRepository.findByRuleId("RULE-VEL-001");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getRuleName()).isEqualTo("Velocity Check");
    }

    @Test
    @DisplayName("Should return empty when ruleId not found")
    void should_ReturnEmpty_When_RuleIdNotFound() {
        // Act
        Optional<FraudRule> found = fraudRuleRepository.findByRuleId("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find only enabled rules")
    void should_FindEnabledRules_When_EnabledFlagTrue() {
        // Act
        List<FraudRule> enabledRules = fraudRuleRepository.findByEnabled(true);

        // Assert
        assertThat(enabledRules).hasSize(2);
        assertThat(enabledRules).extracting("ruleId")
                .containsExactlyInAnyOrder("RULE-VEL-001", "RULE-AMT-001");
    }

    @Test
    @DisplayName("Should find only disabled rules")
    void should_FindDisabledRules_When_EnabledFlagFalse() {
        // Act
        List<FraudRule> disabledRules = fraudRuleRepository.findByEnabled(false);

        // Assert
        assertThat(disabledRules).hasSize(1);
        assertThat(disabledRules.get(0).getRuleId()).isEqualTo("RULE-DIS-001");
    }

    @Test
    @DisplayName("Should find rules by type")
    void should_FindRules_When_RuleTypeProvided() {
        // Act
        List<FraudRule> velocityRules = fraudRuleRepository.findByRuleType(RuleType.VELOCITY);

        // Assert
        assertThat(velocityRules).hasSize(1);
        assertThat(velocityRules.get(0).getRuleName()).isEqualTo("Velocity Check");
    }

    @Test
    @DisplayName("Should find rules by type and enabled status")
    void should_FindRules_When_TypeAndEnabledProvided() {
        // Act
        List<FraudRule> enabledAmountRules = fraudRuleRepository.findByEnabledAndRuleType(true, RuleType.AMOUNT);

        // Assert
        assertThat(enabledAmountRules).hasSize(1);
        assertThat(enabledAmountRules.get(0).getRuleId()).isEqualTo("RULE-AMT-001");
    }

    @Test
    @DisplayName("Should find rule by exact name")
    void should_FindRule_When_ExactNameProvided() {
        // Act
        Optional<FraudRule> rule = fraudRuleRepository.findByRuleName("High Amount");

        // Assert
        assertThat(rule).isPresent();
        assertThat(rule.get().getRuleId()).isEqualTo("RULE-AMT-001");
    }

    @Test
    @DisplayName("Should update rule successfully")
    void should_UpdateRule_When_RuleModified() {
        // Arrange
        FraudRule rule = fraudRuleRepository.findByRuleId("RULE-VEL-001").orElseThrow();
        rule.setEnabled(false);
        rule.setRiskPoints(35);
        rule.setMaxCount(3);

        // Act
        fraudRuleRepository.save(rule);
        FraudRule updated = fraudRuleRepository.findByRuleId("RULE-VEL-001").orElseThrow();

        // Assert
        assertThat(updated.getEnabled()).isFalse();
        assertThat(updated.getRiskPoints()).isEqualTo(35);
        assertThat(updated.getMaxCount()).isEqualTo(3);
        assertThat(updated.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should set createdAt on persist")
    void should_SetCreatedAt_When_RuleSaved() {
        // Arrange
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-TIME-TEST-001")
                .ruleName("Time Based Test")
                .ruleType(RuleType.TIME)
                .enabled(true)
                .startHour(0)
                .endHour(6)
                .riskPoints(10)
                .build();

        // Act
        FraudRule saved = fraudRuleRepository.save(rule);

        // Assert
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should set updatedAt on update")
    void should_SetUpdatedAt_When_RuleUpdated() {
        // Arrange
        FraudRule rule = fraudRuleRepository.findByRuleId("RULE-AMT-001").orElseThrow();
        LocalDateTime beforeUpdate = rule.getUpdatedAt();

        // Wait a bit to ensure timestamp changes
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        rule.setThreshold(new BigDecimal("60000.00"));

        // Act
        fraudRuleRepository.save(rule);
        FraudRule updated = fraudRuleRepository.findByRuleId("RULE-AMT-001").orElseThrow();

        // Assert
        assertThat(updated.getUpdatedAt()).isNotNull();
        assertThat(updated.getUpdatedAt()).isAfter(beforeUpdate != null ? beforeUpdate : updated.getCreatedAt());
    }

    @Test
    @DisplayName("Should delete rule")
    void should_DeleteRule_When_Requested() {
        // Arrange
        FraudRule rule = fraudRuleRepository.findByRuleId("RULE-DIS-001").orElseThrow();

        // Act
        fraudRuleRepository.delete(rule);
        Optional<FraudRule> found = fraudRuleRepository.findByRuleId("RULE-DIS-001");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should handle BigDecimal precision for threshold")
    void should_PreserveBigDecimalPrecision_When_Saved() {
        // Arrange
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-PREC")
                .ruleName("Precise Threshold")
                .ruleType(RuleType.AMOUNT)
                .enabled(true)
                .threshold(new BigDecimal("12345.67"))
                .riskPoints(15)
                .createdAt(LocalDateTime.now())
                .build();

        // Act
        fraudRuleRepository.save(rule);
        FraudRule found = fraudRuleRepository.findByRuleId("RULE-PREC").orElseThrow();

        // Assert
        assertThat(found.getThreshold()).isEqualByComparingTo(new BigDecimal("12345.67"));
        assertThat(found.getThreshold().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should count all rules")
    void should_CountAllRules_When_Called() {
        // Act
        long count = fraudRuleRepository.count();

        // Assert
        assertThat(count).isEqualTo(3L);
    }

    @Test
    @DisplayName("Should find all rules")
    void should_FindAllRules_When_Called() {
        // Act
        List<FraudRule> all = fraudRuleRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should check if rule exists by ruleId")
    void should_ReturnTrue_When_RuleIdExists() {
        // Act
        boolean exists = fraudRuleRepository.existsByRuleId("RULE-VEL-001");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when ruleId does not exist")
    void should_ReturnFalse_When_RuleIdNotExists() {
        // Act
        boolean exists = fraudRuleRepository.existsByRuleId("INVALID");

        // Assert
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should handle null threshold")
    void should_HandleNullThreshold_When_NotApplicable() {
        // Arrange
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-NOTHRESH")
                .ruleName("No Threshold Rule")
                .ruleType(RuleType.PATTERN)
                .enabled(true)
                .threshold(null)
                .riskPoints(15)
                .createdAt(LocalDateTime.now())
                .build();

        // Act
        fraudRuleRepository.save(rule);
        FraudRule found = fraudRuleRepository.findByRuleId("RULE-NOTHRESH").orElseThrow();

        // Assert
        assertThat(found.getThreshold()).isNull();
    }

    @Test
    @DisplayName("Should handle velocity rule parameters")
    void should_SaveVelocityParameters_When_VelocityRule() {
        // Act
        FraudRule found = fraudRuleRepository.findByRuleId("RULE-VEL-001").orElseThrow();

        // Assert
        assertThat(found.getTimeWindowMinutes()).isEqualTo(60);
        assertThat(found.getMaxCount()).isEqualTo(5);
        assertThat(found.getStartHour()).isNull();
        assertThat(found.getEndHour()).isNull();
    }

    @Test
    @DisplayName("Should handle time-based rule parameters")
    void should_SaveTimeParameters_When_TimeRule() {
        // Arrange
        FraudRule timeRule = FraudRule.builder()
                .ruleId("RULE-TIME-002")
                .ruleName("Night Transfer")
                .ruleType(RuleType.TIME)
                .enabled(true)
                .startHour(0)
                .endHour(6)
                .threshold(new BigDecimal("10000.00"))
                .riskPoints(10)
                .createdAt(LocalDateTime.now())
                .build();

        // Act
        fraudRuleRepository.save(timeRule);
        FraudRule found = fraudRuleRepository.findByRuleId("RULE-TIME-002").orElseThrow();

        // Assert
        assertThat(found.getStartHour()).isZero();
        assertThat(found.getEndHour()).isEqualTo(6);
        assertThat(found.getTimeWindowMinutes()).isNull();
        assertThat(found.getMaxCount()).isNull();
    }

    @Test
    @DisplayName("Should handle daily limit rule")
    void should_SaveDailyLimitRule_When_DailyLimitType() {
        // Arrange
        FraudRule dailyRule = FraudRule.builder()
                .ruleId("RULE-DAILY-TEST-001")
                .ruleName("Daily Limit Test")
                .ruleType(RuleType.DAILY_LIMIT)
                .enabled(true)
                .threshold(new BigDecimal("100000.00"))
                .riskPoints(20)
                .createdAt(LocalDateTime.now())
                .build();

        // Act
        fraudRuleRepository.save(dailyRule);
        FraudRule found = fraudRuleRepository.findByRuleId("RULE-DAILY-TEST-001").orElseThrow();

        // Assert
        assertThat(found.getRuleType()).isEqualTo(RuleType.DAILY_LIMIT);
        assertThat(found.getThreshold()).isEqualByComparingTo(new BigDecimal("100000.00"));
    }

    @Test
    @DisplayName("Should handle empty enabled rules list")
    void should_ReturnEmptyList_When_NoEnabledRules() {
        // Arrange
        fraudRuleRepository.deleteAll();

        // Act
        List<FraudRule> enabledRules = fraudRuleRepository.findByEnabled(true);

        // Assert
        assertThat(enabledRules).isEmpty();
    }

    @Test
    @DisplayName("Should return empty for non-existent rule name")
    void should_ReturnEmpty_When_RuleNameNotFound() {
        // Act
        Optional<FraudRule> rule = fraudRuleRepository.findByRuleName("Non Existent Rule");

        // Assert
        assertThat(rule).isEmpty();
    }
}
