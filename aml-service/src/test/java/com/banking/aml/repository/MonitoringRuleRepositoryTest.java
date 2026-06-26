package com.banking.aml.repository;

import com.banking.aml.model.MonitoringRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import com.banking.aml.config.JpaAuditingConfig;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("MonitoringRuleRepository Database Tests")
class MonitoringRuleRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("monitoring_rule_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private MonitoringRuleRepository monitoringRuleRepository;

    private MonitoringRule rule1;
    private MonitoringRule rule2;
    private MonitoringRule rule3;

    @BeforeEach
    void setUp() {
        monitoringRuleRepository.deleteAll();

        rule1 = MonitoringRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleName("Velocity Check")
                .ruleType("VELOCITY")
                .enabled(true)
                .thresholdCount(5)
                .timeWindowMinutes(60)
                .riskPoints(30)
                .description("Detects rapid succession of transfers")
                .build();

        rule2 = MonitoringRule.builder()
                .ruleId("RULE-AMT-001")
                .ruleName("High Amount")
                .ruleType("AMOUNT")
                .enabled(true)
                .thresholdAmount(new BigDecimal("50000.00"))
                .riskPoints(25)
                .description("Flags large transfers")
                .build();

        rule3 = MonitoringRule.builder()
                .ruleId("RULE-DLY-001")
                .ruleName("Daily Limit")
                .ruleType("DAILY_LIMIT")
                .enabled(false)
                .thresholdAmount(new BigDecimal("100000.00"))
                .riskPoints(20)
                .description("Monitors daily transaction volume")
                .build();

        monitoringRuleRepository.saveAll(Arrays.asList(rule1, rule2, rule3));
    }

    @Test
    @DisplayName("Should save monitoring rule successfully")
    void should_SaveRule_When_ValidEntity() {
        // Arrange
        MonitoringRule newRule = MonitoringRule.builder()
                .ruleId("RULE-NEW-001")
                .ruleName("New Rule")
                .ruleType("PATTERN")
                .enabled(true)
                .riskPoints(15)
                .description("New pattern detection rule")
                .build();

        // Act
        MonitoringRule saved = monitoringRuleRepository.save(newRule);

        // Assert
        assertThat(saved.getRuleId()).isEqualTo("RULE-NEW-001");
        assertThat(saved.getRuleType()).isEqualTo("PATTERN");
    }

    @Test
    @DisplayName("Should find enabled rules")
    void should_FindEnabledRules_When_EnabledTrue() {
        // Act
        List<MonitoringRule> enabledRules = monitoringRuleRepository.findByEnabledTrue();

        // Assert
        assertThat(enabledRules).hasSize(2); // rule1 and rule2
        assertThat(enabledRules).extracting("enabled").containsOnly(true);
    }

    @Test
    @DisplayName("Should find rules by rule type")
    void should_FindRules_When_RuleTypeProvided() {
        // Act
        List<MonitoringRule> velocityRules = monitoringRuleRepository.findByRuleType("VELOCITY");

        // Assert
        assertThat(velocityRules).hasSize(1);
        assertThat(velocityRules.get(0).getRuleType()).isEqualTo("VELOCITY");
    }

    @Test
    @DisplayName("Should find enabled rules by type")
    void should_FindEnabledRules_When_TypeAndEnabledProvided() {
        // Act
        List<MonitoringRule> enabledVelocityRules =
                monitoringRuleRepository.findByRuleTypeAndEnabledTrue("VELOCITY");

        // Assert
        assertThat(enabledVelocityRules).hasSize(1);
        assertThat(enabledVelocityRules.get(0).getRuleType()).isEqualTo("VELOCITY");
        assertThat(enabledVelocityRules.get(0).getEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should not find disabled rules when searching enabled by type")
    void should_NotFindDisabledRules_When_SearchingEnabledByType() {
        // Act
        List<MonitoringRule> enabledDailyLimitRules =
                monitoringRuleRepository.findByRuleTypeAndEnabledTrue("DAILY_LIMIT");

        // Assert
        assertThat(enabledDailyLimitRules).isEmpty(); // rule3 is disabled
    }

    @Test
    @DisplayName("Should find rule by rule name")
    void should_FindRule_When_RuleNameProvided() {
        // Act
        Optional<MonitoringRule> found = monitoringRuleRepository.findByRuleName("Velocity Check");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getRuleName()).isEqualTo("Velocity Check");
    }

    @Test
    @DisplayName("Should return empty when rule name not found")
    void should_ReturnEmpty_When_RuleNameNotFound() {
        // Act
        Optional<MonitoringRule> found = monitoringRuleRepository.findByRuleName("Invalid Rule");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should update rule successfully")
    void should_UpdateRule_When_Modified() {
        // Arrange
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();
        rule.setEnabled(false);
        rule.setRiskPoints(35);

        // Act
        monitoringRuleRepository.save(rule);
        MonitoringRule updated = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();

        // Assert
        assertThat(updated.getEnabled()).isFalse();
        assertThat(updated.getRiskPoints()).isEqualTo(35);
    }

    @Test
    @DisplayName("Should delete rule successfully")
    void should_DeleteRule_When_Requested() {
        // Arrange
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-DLY-001").orElseThrow();

        // Act
        monitoringRuleRepository.delete(rule);
        Optional<MonitoringRule> found = monitoringRuleRepository.findById("RULE-DLY-001");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all rules")
    void should_CountAllRules_When_Called() {
        // Act
        long count = monitoringRuleRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all rules")
    void should_FindAllRules_When_Called() {
        // Act
        List<MonitoringRule> all = monitoringRuleRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle rules with different types")
    void should_HandleDifferentTypes_When_Queried() {
        // Act
        List<MonitoringRule> velocityRules = monitoringRuleRepository.findByRuleType("VELOCITY");
        List<MonitoringRule> amountRules = monitoringRuleRepository.findByRuleType("AMOUNT");
        List<MonitoringRule> dailyLimitRules = monitoringRuleRepository.findByRuleType("DAILY_LIMIT");

        // Assert
        assertThat(velocityRules).hasSize(1);
        assertThat(amountRules).hasSize(1);
        assertThat(dailyLimitRules).hasSize(1);
    }

    @Test
    @DisplayName("Should handle rules with threshold amount")
    void should_HandleThresholdAmount_When_Saved() {
        // Act
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-AMT-001").orElseThrow();

        // Assert
        assertThat(rule.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Should handle rules with threshold count and time window")
    void should_HandleCountAndTimeWindow_When_Saved() {
        // Act
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();

        // Assert
        assertThat(rule.getThresholdCount()).isEqualTo(5);
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(60);
    }

    @Test
    @DisplayName("Should handle rules with different risk points")
    void should_HandleDifferentRiskPoints_When_Saved() {
        // Act
        List<MonitoringRule> all = monitoringRuleRepository.findAll();

        // Assert
        assertThat(all).extracting("riskPoints").contains(30, 25, 20);
    }

    @Test
    @DisplayName("Should handle rule description")
    void should_HandleDescription_When_Saved() {
        // Act
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();

        // Assert
        assertThat(rule.getDescription()).isEqualTo("Detects rapid succession of transfers");
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange
        MonitoringRule ruleWithNulls = MonitoringRule.builder()
                .ruleId("RULE-NULLS")
                .ruleName("Nulls Rule")
                .ruleType("PATTERN")
                .enabled(true)
                .riskPoints(10)
                .build();

        // Act
        MonitoringRule saved = monitoringRuleRepository.save(ruleWithNulls);
        MonitoringRule found = monitoringRuleRepository.findById(saved.getRuleId()).orElseThrow();

        // Assert
        assertThat(found.getThresholdAmount()).isNull();
        assertThat(found.getThresholdCount()).isNull();
        assertThat(found.getTimeWindowMinutes()).isNull();
        assertThat(found.getDescription()).isNull();
    }

    @Test
    @DisplayName("Should handle enabling and disabling rules")
    void should_HandleEnableDisable_When_Modified() {
        // Arrange
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();
        assertThat(rule.getEnabled()).isTrue();

        // Act - Disable
        rule.setEnabled(false);
        monitoringRuleRepository.save(rule);
        MonitoringRule disabled = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();

        // Assert - Disabled
        assertThat(disabled.getEnabled()).isFalse();
        assertThat(monitoringRuleRepository.findByEnabledTrue()).hasSize(1); // Only rule2 now

        // Act - Re-enable
        disabled.setEnabled(true);
        monitoringRuleRepository.save(disabled);
        MonitoringRule enabled = monitoringRuleRepository.findById("RULE-VEL-001").orElseThrow();

        // Assert - Enabled
        assertThat(enabled.getEnabled()).isTrue();
        assertThat(monitoringRuleRepository.findByEnabledTrue()).hasSize(2); // rule1 and rule2
    }

    @Test
    @DisplayName("Should find rules by type including disabled")
    void should_FindAllByType_When_IncludingDisabled() {
        // Act
        List<MonitoringRule> allDailyLimitRules = monitoringRuleRepository.findByRuleType("DAILY_LIMIT");
        List<MonitoringRule> enabledDailyLimitRules =
                monitoringRuleRepository.findByRuleTypeAndEnabledTrue("DAILY_LIMIT");

        // Assert
        assertThat(allDailyLimitRules).hasSize(1); // rule3 (disabled)
        assertThat(enabledDailyLimitRules).isEmpty(); // rule3 is disabled
    }

    @Test
    @DisplayName("Should handle updating threshold values")
    void should_UpdateThresholds_When_Modified() {
        // Arrange
        MonitoringRule rule = monitoringRuleRepository.findById("RULE-AMT-001").orElseThrow();

        // Act
        rule.setThresholdAmount(new BigDecimal("75000.00"));
        monitoringRuleRepository.save(rule);
        MonitoringRule updated = monitoringRuleRepository.findById("RULE-AMT-001").orElseThrow();

        // Assert
        assertThat(updated.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("75000.00"));
    }

    @Test
    @DisplayName("Should handle rule ID format")
    void should_HandleRuleIdFormat_When_Saved() {
        // Act
        List<MonitoringRule> all = monitoringRuleRepository.findAll();

        // Assert
        assertThat(all).extracting("ruleId")
                .allMatch(id -> ((String) id).startsWith("RULE-"));
    }
}
