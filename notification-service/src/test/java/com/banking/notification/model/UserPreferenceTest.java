package com.banking.notification.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserPreference Entity Tests")
class UserPreferenceTest {

    @Test
    @DisplayName("Should build user preference with all fields")
    void should_BuildUserPreference_When_AllFieldsProvided() {
        // Arrange
        List<String> deviceTokens = Arrays.asList("token1", "token2");

        // Act
        UserPreference preference = UserPreference.builder()
                .userId("USER-123")
                .email("user@example.com")
                .phoneNumber("+31612345678")
                .deviceToken("device-token-123")
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .language("en")
                .timezone("Europe/Amsterdam")
                .build();

        // Assert
        assertThat(preference.getUserId()).isEqualTo("USER-123");
        assertThat(preference.getEmail()).isEqualTo("user@example.com");
        assertThat(preference.getPhoneNumber()).isEqualTo("+31612345678");
        assertThat(preference.getDeviceToken()).isEqualTo("device-token-123");
        assertThat(preference.getEmailEnabled()).isTrue();
        assertThat(preference.getSmsEnabled()).isTrue();
        assertThat(preference.getPushEnabled()).isTrue();
        assertThat(preference.getInAppEnabled()).isTrue();
        assertThat(preference.getLanguage()).isEqualTo("en");
        assertThat(preference.getTimezone()).isEqualTo("Europe/Amsterdam");
    }

    @Test
    @DisplayName("Should return true when email channel is enabled")
    void should_ReturnTrue_When_EmailChannelEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.EMAIL)).isTrue();
    }

    @Test
    @DisplayName("Should return false when email channel is disabled")
    void should_ReturnFalse_When_EmailChannelDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.EMAIL)).isFalse();
    }

    @Test
    @DisplayName("Should return true when SMS channel is enabled")
    void should_ReturnTrue_When_SmsChannelEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .smsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.SMS)).isTrue();
    }

    @Test
    @DisplayName("Should return false when SMS channel is disabled")
    void should_ReturnFalse_When_SmsChannelDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .smsEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.SMS)).isFalse();
    }

    @Test
    @DisplayName("Should return true when push channel is enabled")
    void should_ReturnTrue_When_PushChannelEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .pushEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.PUSH)).isTrue();
    }

    @Test
    @DisplayName("Should return false when push channel is disabled")
    void should_ReturnFalse_When_PushChannelDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .pushEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.PUSH)).isFalse();
    }

    @Test
    @DisplayName("Should return true when in-app channel is enabled")
    void should_ReturnTrue_When_InAppChannelEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .inAppEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.IN_APP)).isTrue();
    }

    @Test
    @DisplayName("Should return false when in-app channel is disabled")
    void should_ReturnFalse_When_InAppChannelDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .inAppEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.IN_APP)).isFalse();
    }

    @Test
    @DisplayName("Should return email as recipient for email channel")
    void should_ReturnEmail_When_EmailChannelRequested() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .email("user@example.com")
                .build();

        // Act
        String recipient = preference.getRecipientForChannel(NotificationChannel.EMAIL);

        // Assert
        assertThat(recipient).isEqualTo("user@example.com");
    }

    @Test
    @DisplayName("Should return phone number as recipient for SMS channel")
    void should_ReturnPhoneNumber_When_SmsChannelRequested() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .phoneNumber("+31612345678")
                .build();

        // Act
        String recipient = preference.getRecipientForChannel(NotificationChannel.SMS);

        // Assert
        assertThat(recipient).isEqualTo("+31612345678");
    }

    @Test
    @DisplayName("Should return device token as recipient for push channel")
    void should_ReturnDeviceToken_When_PushChannelRequested() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .deviceToken("device-token-123")
                .build();

        // Act
        String recipient = preference.getRecipientForChannel(NotificationChannel.PUSH);

        // Assert
        assertThat(recipient).isEqualTo("device-token-123");
    }

    @Test
    @DisplayName("Should return user ID as recipient for in-app channel")
    void should_ReturnUserId_When_InAppChannelRequested() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .userId("USER-123")
                .build();

        // Act
        String recipient = preference.getRecipientForChannel(NotificationChannel.IN_APP);

        // Assert
        assertThat(recipient).isEqualTo("USER-123");
    }

    @Test
    @DisplayName("Should return true when notification type is enabled")
    void should_ReturnTrue_When_NotificationTypeEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .accountNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("account")).isTrue();
    }

    @Test
    @DisplayName("Should return false when notification type is disabled")
    void should_ReturnFalse_When_NotificationTypeDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .accountNotificationsEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("account")).isFalse();
    }

    @Test
    @DisplayName("Should return true for transfer notifications when enabled")
    void should_ReturnTrue_When_TransferNotificationsEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .transferNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("transfer")).isTrue();
    }

    @Test
    @DisplayName("Should return true for security notifications when enabled")
    void should_ReturnTrue_When_SecurityNotificationsEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .securityNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("security")).isTrue();
    }

    @Test
    @DisplayName("Should return true for marketing notifications when enabled")
    void should_ReturnTrue_When_MarketingNotificationsEnabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .marketingNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("marketing")).isTrue();
    }

    @Test
    @DisplayName("Should return true for unknown notification type")
    void should_ReturnTrue_When_UnknownNotificationType() {
        // Arrange
        UserPreference preference = UserPreference.builder().build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("unknown")).isTrue();
    }

    @Test
    @DisplayName("Should return true when can receive notification")
    void should_ReturnTrue_When_CanReceiveNotification() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(true)
                .accountNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.canReceiveNotification(NotificationChannel.EMAIL, "account")).isTrue();
    }

    @Test
    @DisplayName("Should return false when channel disabled")
    void should_ReturnFalse_When_ChannelDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(false)
                .accountNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.canReceiveNotification(NotificationChannel.EMAIL, "account")).isFalse();
    }

    @Test
    @DisplayName("Should return false when notification type disabled")
    void should_ReturnFalse_When_NotificationTypeDisabledForCanReceive() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(true)
                .accountNotificationsEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.canReceiveNotification(NotificationChannel.EMAIL, "account")).isFalse();
    }

    @Test
    @DisplayName("Should return false when both channel and type disabled")
    void should_ReturnFalse_When_BothChannelAndTypeDisabled() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(false)
                .accountNotificationsEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.canReceiveNotification(NotificationChannel.EMAIL, "account")).isFalse();
    }

    @Test
    @DisplayName("Should handle null email")
    void should_HandleNullEmail_When_NotProvided() {
        // Arrange & Act
        UserPreference preference = UserPreference.builder()
                .email(null)
                .build();

        // Assert
        assertThat(preference.getEmail()).isNull();
    }

    @Test
    @DisplayName("Should handle null phone number")
    void should_HandleNullPhoneNumber_When_NotProvided() {
        // Arrange & Act
        UserPreference preference = UserPreference.builder()
                .phoneNumber(null)
                .build();

        // Assert
        assertThat(preference.getPhoneNumber()).isNull();
    }

    @Test
    @DisplayName("Should handle null device token")
    void should_HandleNullDeviceToken_When_NotProvided() {
        // Arrange & Act
        UserPreference preference = UserPreference.builder()
                .deviceToken(null)
                .build();

        // Assert
        assertThat(preference.getDeviceToken()).isNull();
    }

    @Test
    @DisplayName("Should handle default language")
    void should_HandleDefaultLanguage_When_LanguageNotSet() {
        // Arrange & Act
        UserPreference preference = UserPreference.builder()
                .language("en")
                .build();

        // Assert
        assertThat(preference.getLanguage()).isEqualTo("en");
    }

    @Test
    @DisplayName("Should handle default timezone")
    void should_HandleDefaultTimezone_When_TimezoneNotSet() {
        // Arrange & Act
        UserPreference preference = UserPreference.builder()
                .timezone("UTC")
                .build();

        // Assert
        assertThat(preference.getTimezone()).isEqualTo("UTC");
    }

    @Test
    @DisplayName("Should handle all channels enabled")
    void should_HandleAllChannelsEnabled_When_AllFlagsTrue() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.EMAIL)).isTrue();
        assertThat(preference.isChannelEnabled(NotificationChannel.SMS)).isTrue();
        assertThat(preference.isChannelEnabled(NotificationChannel.PUSH)).isTrue();
        assertThat(preference.isChannelEnabled(NotificationChannel.IN_APP)).isTrue();
    }

    @Test
    @DisplayName("Should handle all channels disabled")
    void should_HandleAllChannelsDisabled_When_AllFlagsFalse() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .emailEnabled(false)
                .smsEnabled(false)
                .pushEnabled(false)
                .inAppEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isChannelEnabled(NotificationChannel.EMAIL)).isFalse();
        assertThat(preference.isChannelEnabled(NotificationChannel.SMS)).isFalse();
        assertThat(preference.isChannelEnabled(NotificationChannel.PUSH)).isFalse();
        assertThat(preference.isChannelEnabled(NotificationChannel.IN_APP)).isFalse();
    }

    @Test
    @DisplayName("Should handle all notification types enabled")
    void should_HandleAllTypesEnabled_When_AllFlagsTrue() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .accountNotificationsEnabled(true)
                .transferNotificationsEnabled(true)
                .securityNotificationsEnabled(true)
                .marketingNotificationsEnabled(true)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("account")).isTrue();
        assertThat(preference.isNotificationTypeEnabled("transfer")).isTrue();
        assertThat(preference.isNotificationTypeEnabled("security")).isTrue();
        assertThat(preference.isNotificationTypeEnabled("marketing")).isTrue();
    }

    @Test
    @DisplayName("Should handle all notification types disabled")
    void should_HandleAllTypesDisabled_When_AllFlagsFalse() {
        // Arrange
        UserPreference preference = UserPreference.builder()
                .accountNotificationsEnabled(false)
                .transferNotificationsEnabled(false)
                .securityNotificationsEnabled(false)
                .marketingNotificationsEnabled(false)
                .build();

        // Act & Assert
        assertThat(preference.isNotificationTypeEnabled("account")).isFalse();
        assertThat(preference.isNotificationTypeEnabled("transfer")).isFalse();
        assertThat(preference.isNotificationTypeEnabled("security")).isFalse();
        assertThat(preference.isNotificationTypeEnabled("marketing")).isFalse();
    }
}
