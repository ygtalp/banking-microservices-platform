package com.banking.fraud.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("FraudRule Entity Tests")
class FraudRuleTest {

    @Test
    @DisplayName("Should build fraud rule with all fields")
    void should_BuildFraudRule_When_AllFieldsProvided() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();

        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleName("Velocity Check")
                .description("Detects multiple transfers in short time")
                .ruleType(RuleType.VELOCITY)
                .enabled(true)
                .threshold(null)
                .timeWindowMinutes(60)
                .maxCount(5)
                .riskPoints(30)
                .startHour(null)
                .endHour(null)
                .createdAt(now)
                .updatedAt(now)
                .build();

        // Assert
        assertThat(rule.getRuleId()).isEqualTo("RULE-VEL-001");
        assertThat(rule.getRuleName()).isEqualTo("Velocity Check");
        assertThat(rule.getDescription()).isEqualTo("Detects multiple transfers in short time");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.VELOCITY);
        assertThat(rule.getEnabled()).isTrue();
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(60);
        assertThat(rule.getMaxCount()).isEqualTo(5);
        assertThat(rule.getRiskPoints()).isEqualTo(30);
    }

    @Test
    @DisplayName("Should build amount-based rule")
    void should_BuildAmountRule_When_ThresholdProvided() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-AMT-001")
                .ruleName("High Amount Check")
                .ruleType(RuleType.AMOUNT)
                .enabled(true)
                .threshold(new BigDecimal("50000.00"))
                .riskPoints(25)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo(RuleType.AMOUNT);
        assertThat(rule.getThreshold()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(rule.getRiskPoints()).isEqualTo(25);
        assertThat(rule.getTimeWindowMinutes()).isNull();
        assertThat(rule.getMaxCount()).isNull();
    }

    @Test
    @DisplayName("Should build time-based rule")
    void should_BuildTimeRule_When_HoursProvided() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-TIME-001")
                .ruleName("Night Transfer Check")
                .ruleType(RuleType.TIME)
                .enabled(true)
                .startHour(0)
                .endHour(6)
                .threshold(new BigDecimal("10000.00"))
                .riskPoints(10)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo(RuleType.TIME);
        assertThat(rule.getStartHour()).isZero();
        assertThat(rule.getEndHour()).isEqualTo(6);
        assertThat(rule.getThreshold()).isEqualByComparingTo(new BigDecimal("10000.00"));
        assertThat(rule.getRiskPoints()).isEqualTo(10);
    }

    @Test
    @DisplayName("Should build daily limit rule")
    void should_BuildDailyLimitRule_When_DailyThresholdProvided() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-DAILY-001")
                .ruleName("Daily Limit Check")
                .ruleType(RuleType.DAILY_LIMIT)
                .enabled(true)
                .threshold(new BigDecimal("100000.00"))
                .riskPoints(20)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo(RuleType.DAILY_LIMIT);
        assertThat(rule.getThreshold()).isEqualByComparingTo(new BigDecimal("100000.00"));
        assertThat(rule.getRiskPoints()).isEqualTo(20);
    }

    @Test
    @DisplayName("Should build pattern rule")
    void should_BuildPatternRule_When_PatternDetectionNeeded() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-PAT-001")
                .ruleName("Unusual Pattern Check")
                .description("Detects rapid succession and unusual amounts")
                .ruleType(RuleType.PATTERN)
                .enabled(true)
                .riskPoints(20)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo(RuleType.PATTERN);
        assertThat(rule.getRiskPoints()).isEqualTo(20);
    }

    @Test
    @DisplayName("Should default enabled to true")
    void should_DefaultEnabledToTrue_When_NotProvided() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-DEF")
                .ruleName("Default Rule")
                .ruleType(RuleType.AMOUNT)
                .riskPoints(10)
                .build();

        // Assert
        assertThat(rule.getEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should allow disabled rule")
    void should_AllowDisabledRule_When_ExplicitlyDisabled() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-DIS")
                .ruleName("Disabled Rule")
                .ruleType(RuleType.AMOUNT)
                .enabled(false)
                .riskPoints(10)
                .build();

        // Assert
        assertThat(rule.getEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should set createdAt on prePersist")
    void should_SetCreatedAt_When_PrePersistCalled() {
        // Arrange
        FraudRule rule = new FraudRule();

        // Act
        rule.onCreate();

        // Assert
        assertThat(rule.getCreatedAt()).isNotNull();
        assertThat(rule.getCreatedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should not override createdAt if already set")
    void should_NotOverrideCreatedAt_When_AlreadySet() {
        // Arrange
        LocalDateTime customTime = LocalDateTime.of(2024, 1, 1, 12, 0);
        FraudRule rule = new FraudRule();
        rule.setCreatedAt(customTime);

        // Act
        rule.onCreate();

        // Assert
        assertThat(rule.getCreatedAt()).isEqualTo(customTime);
    }

    @Test
    @DisplayName("Should set updatedAt on preUpdate")
    void should_SetUpdatedAt_When_PreUpdateCalled() {
        // Arrange
        FraudRule rule = new FraudRule();

        // Act
        rule.onUpdate();

        // Assert
        assertThat(rule.getUpdatedAt()).isNotNull();
        assertThat(rule.getUpdatedAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should handle velocity rule parameters")
    void should_HandleVelocityParameters_When_VelocityRuleCreated() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-VEL-002")
                .ruleName("Strict Velocity")
                .ruleType(RuleType.VELOCITY)
                .enabled(true)
                .timeWindowMinutes(30)
                .maxCount(3)
                .riskPoints(35)
                .build();

        // Assert
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(30);
        assertThat(rule.getMaxCount()).isEqualTo(3);
        assertThat(rule.getRiskPoints()).isEqualTo(35);
    }

    @Test
    @DisplayName("Should handle high risk points")
    void should_HandleHighRiskPoints_When_CriticalRule() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-CRIT")
                .ruleName("Critical Amount")
                .ruleType(RuleType.AMOUNT)
                .enabled(true)
                .threshold(new BigDecimal("200000.00"))
                .riskPoints(80)
                .build();

        // Assert
        assertThat(rule.getRiskPoints()).isEqualTo(80);
        assertThat(rule.getThreshold()).isEqualByComparingTo(new BigDecimal("200000.00"));
    }

    @Test
    @DisplayName("Should handle low risk points")
    void should_HandleLowRiskPoints_When_MinorRule() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-MIN")
                .ruleName("Minor Check")
                .ruleType(RuleType.PATTERN)
                .enabled(true)
                .riskPoints(5)
                .build();

        // Assert
        assertThat(rule.getRiskPoints()).isEqualTo(5);
    }

    @Test
    @DisplayName("Should handle multiple time windows")
    void should_HandleTimeWindow_When_DifferentDurations() {
        // Act
        FraudRule shortWindow = FraudRule.builder()
                .ruleId("RULE-SHORT")
                .ruleName("Short Window")
                .ruleType(RuleType.VELOCITY)
                .timeWindowMinutes(15)
                .maxCount(2)
                .riskPoints(25)
                .build();

        FraudRule longWindow = FraudRule.builder()
                .ruleId("RULE-LONG")
                .ruleName("Long Window")
                .ruleType(RuleType.VELOCITY)
                .timeWindowMinutes(120)
                .maxCount(10)
                .riskPoints(20)
                .build();

        // Assert
        assertThat(shortWindow.getTimeWindowMinutes()).isEqualTo(15);
        assertThat(longWindow.getTimeWindowMinutes()).isEqualTo(120);
    }

    @Test
    @DisplayName("Should handle business hours rule")
    void should_HandleBusinessHours_When_TimeBasedRule() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-BUS")
                .ruleName("Business Hours Check")
                .ruleType(RuleType.TIME)
                .enabled(true)
                .startHour(9)
                .endHour(17)
                .threshold(new BigDecimal("20000.00"))
                .riskPoints(15)
                .build();

        // Assert
        assertThat(rule.getStartHour()).isEqualTo(9);
        assertThat(rule.getEndHour()).isEqualTo(17);
    }

    @Test
    @DisplayName("Should handle overnight hours rule")
    void should_HandleOvernightHours_When_NightRule() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-NIGHT")
                .ruleName("Overnight Check")
                .ruleType(RuleType.TIME)
                .enabled(true)
                .startHour(22)
                .endHour(6)
                .threshold(new BigDecimal("5000.00"))
                .riskPoints(20)
                .build();

        // Assert
        assertThat(rule.getStartHour()).isEqualTo(22);
        assertThat(rule.getEndHour()).isEqualTo(6);
    }

    @Test
    @DisplayName("Should support BigDecimal precision for threshold")
    void should_SupportBigDecimalPrecision_When_ThresholdHasDecimals() {
        // Act
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-PREC")
                .ruleName("Precise Threshold")
                .ruleType(RuleType.AMOUNT)
                .enabled(true)
                .threshold(new BigDecimal("12345.67"))
                .riskPoints(15)
                .build();

        // Assert
        assertThat(rule.getThreshold()).isEqualByComparingTo(new BigDecimal("12345.67"));
        assertThat(rule.getThreshold().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should be serializable")
    void should_BeSerializable_When_ImplementsSerializable() {
        // Arrange
        FraudRule rule = FraudRule.builder()
                .ruleId("RULE-SER")
                .ruleName("Serializable Rule")
                .ruleType(RuleType.AMOUNT)
                .riskPoints(10)
                .build();

        // Assert
        assertThat(rule).isInstanceOf(java.io.Serializable.class);
    }
}
