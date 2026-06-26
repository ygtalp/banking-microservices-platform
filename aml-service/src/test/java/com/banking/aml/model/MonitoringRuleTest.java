package com.banking.aml.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("MonitoringRule Entity Tests")
class MonitoringRuleTest {

    @Test
    @DisplayName("Should build monitoring rule with all fields")
    void should_BuildMonitoringRule_When_AllFieldsProvided() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleName("Velocity Check")
                .ruleType("VELOCITY")
                .enabled(true)
                .thresholdAmount(new BigDecimal("10000.00"))
                .thresholdCount(5)
                .timeWindowMinutes(60)
                .riskPoints(30)
                .description("Detects rapid succession of transfers")
                .build();

        // Assert
        assertThat(rule.getRuleId()).isEqualTo("RULE-VEL-001");
        assertThat(rule.getRuleName()).isEqualTo("Velocity Check");
        assertThat(rule.getRuleType()).isEqualTo("VELOCITY");
        assertThat(rule.getEnabled()).isTrue();
        assertThat(rule.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("10000.00"));
        assertThat(rule.getThresholdCount()).isEqualTo(5);
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(60);
        assertThat(rule.getRiskPoints()).isEqualTo(30);
        assertThat(rule.getDescription()).isEqualTo("Detects rapid succession of transfers");
    }

    @Test
    @DisplayName("Should set default enabled to true on pre-persist")
    void should_SetDefaultEnabled_When_PrePersistCalled() {
        // Arrange
        MonitoringRule rule = new MonitoringRule();

        // Act
        rule.prePersist();

        // Assert
        assertThat(rule.getEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should not override existing enabled status on pre-persist")
    void should_KeepExistingEnabled_When_PrePersistCalled() {
        // Arrange
        MonitoringRule rule = MonitoringRule.builder()
                .enabled(false)
                .build();

        // Act
        rule.prePersist();

        // Assert
        assertThat(rule.getEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should handle VELOCITY rule type")
    void should_HandleVelocityRule_When_RuleTypeSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleType("VELOCITY")
                .thresholdCount(5)
                .timeWindowMinutes(60)
                .riskPoints(30)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("VELOCITY");
        assertThat(rule.getThresholdCount()).isNotNull();
        assertThat(rule.getTimeWindowMinutes()).isNotNull();
    }

    @Test
    @DisplayName("Should handle AMOUNT rule type")
    void should_HandleAmountRule_When_RuleTypeSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleType("AMOUNT")
                .thresholdAmount(new BigDecimal("50000.00"))
                .riskPoints(25)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("AMOUNT");
        assertThat(rule.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Should handle DAILY_LIMIT rule type")
    void should_HandleDailyLimitRule_When_RuleTypeSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleType("DAILY_LIMIT")
                .thresholdAmount(new BigDecimal("100000.00"))
                .riskPoints(20)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("DAILY_LIMIT");
        assertThat(rule.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("100000.00"));
    }

    @Test
    @DisplayName("Should handle PATTERN rule type")
    void should_HandlePatternRule_When_RuleTypeSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleType("PATTERN")
                .timeWindowMinutes(2)
                .riskPoints(15)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("PATTERN");
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should handle STRUCTURING rule type")
    void should_HandleStructuringRule_When_RuleTypeSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleType("STRUCTURING")
                .thresholdAmount(new BigDecimal("9000.00"))
                .thresholdCount(3)
                .timeWindowMinutes(1440) // 24 hours
                .riskPoints(40)
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("STRUCTURING");
        assertThat(rule.getThresholdAmount()).isNotNull();
        assertThat(rule.getThresholdCount()).isEqualTo(3);
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(1440);
    }

    @Test
    @DisplayName("Should handle BigDecimal threshold amount precision")
    void should_HandleBigDecimalPrecision_When_ThresholdSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .thresholdAmount(new BigDecimal("12345.67"))
                .build();

        // Assert
        assertThat(rule.getThresholdAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
    }

    @Test
    @DisplayName("Should handle low risk points")
    void should_HandleLowRiskPoints_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .riskPoints(10)
                .build();

        // Assert
        assertThat(rule.getRiskPoints()).isEqualTo(10);
    }

    @Test
    @DisplayName("Should handle medium risk points")
    void should_HandleMediumRiskPoints_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .riskPoints(30)
                .build();

        // Assert
        assertThat(rule.getRiskPoints()).isEqualTo(30);
    }

    @Test
    @DisplayName("Should handle high risk points")
    void should_HandleHighRiskPoints_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .riskPoints(50)
                .build();

        // Assert
        assertThat(rule.getRiskPoints()).isEqualTo(50);
    }

    @Test
    @DisplayName("Should handle short time window")
    void should_HandleShortTimeWindow_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .timeWindowMinutes(5)
                .build();

        // Assert
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(5);
    }

    @Test
    @DisplayName("Should handle medium time window")
    void should_HandleMediumTimeWindow_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .timeWindowMinutes(60)
                .build();

        // Assert
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(60);
    }

    @Test
    @DisplayName("Should handle long time window")
    void should_HandleLongTimeWindow_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .timeWindowMinutes(1440) // 24 hours
                .build();

        // Assert
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(1440);
    }

    @Test
    @DisplayName("Should handle small threshold count")
    void should_HandleSmallThresholdCount_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .thresholdCount(3)
                .build();

        // Assert
        assertThat(rule.getThresholdCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("Should handle large threshold count")
    void should_HandleLargeThresholdCount_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .thresholdCount(10)
                .build();

        // Assert
        assertThat(rule.getThresholdCount()).isEqualTo(10);
    }

    @Test
    @DisplayName("Should handle rule description")
    void should_HandleDescription_When_Set() {
        // Arrange
        String description = "This rule detects suspicious patterns in transaction behavior";

        // Act
        MonitoringRule rule = MonitoringRule.builder()
                .description(description)
                .build();

        // Assert
        assertThat(rule.getDescription()).isEqualTo(description);
    }

    @Test
    @DisplayName("Should handle long rule description")
    void should_HandleLongDescription_When_Set() {
        // Arrange
        String longDescription = "This rule monitors transaction velocity to detect rapid succession " +
                "of transfers that may indicate money laundering activities. It triggers when more than " +
                "the threshold number of transactions occur within the specified time window. " +
                "The rule assigns risk points based on the severity of the violation.";

        // Act
        MonitoringRule rule = MonitoringRule.builder()
                .description(longDescription)
                .build();

        // Assert
        assertThat(rule.getDescription()).hasSize(longDescription.length());
        assertThat(rule.getDescription()).contains("velocity");
        assertThat(rule.getDescription()).contains("money laundering");
    }

    @Test
    @DisplayName("Should handle enabled rule")
    void should_HandleEnabledRule_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .enabled(true)
                .build();

        // Assert
        assertThat(rule.getEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should handle disabled rule")
    void should_HandleDisabledRule_When_Set() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .enabled(false)
                .build();

        // Assert
        assertThat(rule.getEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleId("RULE-001")
                .ruleName("Test Rule")
                .ruleType("AMOUNT")
                .riskPoints(20)
                .build();

        // Assert
        assertThat(rule.getThresholdAmount()).isNull();
        assertThat(rule.getThresholdCount()).isNull();
        assertThat(rule.getTimeWindowMinutes()).isNull();
        assertThat(rule.getDescription()).isNull();
    }

    @Test
    @DisplayName("Should handle rule ID with specific format")
    void should_HandleRuleId_When_SpecificFormatProvided() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleType("VELOCITY")
                .build();

        // Assert
        assertThat(rule.getRuleId()).startsWith("RULE-");
        assertThat(rule.getRuleId()).contains("VEL");
    }

    @Test
    @DisplayName("Should handle rule with all parameters for velocity check")
    void should_HandleCompleteVelocityRule_When_AllParametersSet() {
        // Arrange & Act
        MonitoringRule rule = MonitoringRule.builder()
                .ruleId("RULE-VEL-001")
                .ruleName("High Frequency Transfer Detection")
                .ruleType("VELOCITY")
                .enabled(true)
                .thresholdCount(5)
                .timeWindowMinutes(60)
                .riskPoints(30)
                .description("Detects 5+ transfers within 60 minutes")
                .build();

        // Assert
        assertThat(rule.getRuleType()).isEqualTo("VELOCITY");
        assertThat(rule.getThresholdCount()).isEqualTo(5);
        assertThat(rule.getTimeWindowMinutes()).isEqualTo(60);
        assertThat(rule.getRiskPoints()).isEqualTo(30);
        assertThat(rule.getEnabled()).isTrue();
    }
}
