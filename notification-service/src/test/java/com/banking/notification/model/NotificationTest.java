package com.banking.notification.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Notification Entity Tests")
class NotificationTest {

    @Test
    @DisplayName("Should build notification with all fields")
    void should_BuildNotification_When_AllFieldsProvided() {
        // Arrange
        Map<String, String> parameters = new HashMap<>();
        parameters.put("accountNumber", "ACC-123");
        parameters.put("amount", "1000.00");

        // Act
        Notification notification = Notification.builder()
                .notificationId("NOTIF-123456789012")
                .userId("USER-123")
                .channel(NotificationChannel.EMAIL)
                .status(NotificationStatus.PENDING)
                .priority(NotificationPriority.HIGH)
                .recipient("user@example.com")
                .subject("Test Notification")
                .content("This is a test notification")
                .templateCode("WELCOME_EMAIL")
                .parameters(parameters)
                .retryCount(0)
                .maxRetries(3)
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .build();

        // Assert
        assertThat(notification.getNotificationId()).isEqualTo("NOTIF-123456789012");
        assertThat(notification.getUserId()).isEqualTo("USER-123");
        assertThat(notification.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(notification.getPriority()).isEqualTo(NotificationPriority.HIGH);
        assertThat(notification.getRecipient()).isEqualTo("user@example.com");
        assertThat(notification.getSubject()).isEqualTo("Test Notification");
        assertThat(notification.getContent()).isEqualTo("This is a test notification");
        assertThat(notification.getTemplateCode()).isEqualTo("WELCOME_EMAIL");
        assertThat(notification.getParameters()).hasSize(2);
        assertThat(notification.getRetryCount()).isZero();
        assertThat(notification.getMaxRetries()).isEqualTo(3);
        assertThat(notification.getScheduledAt()).isNotNull();
    }

    @Test
    @DisplayName("Should handle all notification statuses")
    void should_HandleAllStatuses_When_StatusSet() {
        // Test PENDING
        Notification pending = Notification.builder().status(NotificationStatus.PENDING).build();
        assertThat(pending.getStatus()).isEqualTo(NotificationStatus.PENDING);

        // Test SENT
        Notification sent = Notification.builder().status(NotificationStatus.SENT).build();
        assertThat(sent.getStatus()).isEqualTo(NotificationStatus.SENT);

        // Test DELIVERED
        Notification delivered = Notification.builder().status(NotificationStatus.DELIVERED).build();
        assertThat(delivered.getStatus()).isEqualTo(NotificationStatus.DELIVERED);

        // Test FAILED
        Notification failed = Notification.builder().status(NotificationStatus.FAILED).build();
        assertThat(failed.getStatus()).isEqualTo(NotificationStatus.FAILED);

        // Test CANCELLED
        Notification cancelled = Notification.builder().status(NotificationStatus.CANCELLED).build();
        assertThat(cancelled.getStatus()).isEqualTo(NotificationStatus.CANCELLED);

        // Test READ
        Notification read = Notification.builder().status(NotificationStatus.READ).build();
        assertThat(read.getStatus()).isEqualTo(NotificationStatus.READ);
    }

    @Test
    @DisplayName("Should handle all notification channels")
    void should_HandleAllChannels_When_ChannelSet() {
        // Test EMAIL
        Notification email = Notification.builder().channel(NotificationChannel.EMAIL).build();
        assertThat(email.getChannel()).isEqualTo(NotificationChannel.EMAIL);

        // Test SMS
        Notification sms = Notification.builder().channel(NotificationChannel.SMS).build();
        assertThat(sms.getChannel()).isEqualTo(NotificationChannel.SMS);

        // Test PUSH
        Notification push = Notification.builder().channel(NotificationChannel.PUSH).build();
        assertThat(push.getChannel()).isEqualTo(NotificationChannel.PUSH);

        // Test IN_APP
        Notification inApp = Notification.builder().channel(NotificationChannel.IN_APP).build();
        assertThat(inApp.getChannel()).isEqualTo(NotificationChannel.IN_APP);
    }

    @Test
    @DisplayName("Should handle all notification priorities")
    void should_HandleAllPriorities_When_PrioritySet() {
        // Test LOW
        Notification low = Notification.builder().priority(NotificationPriority.LOW).build();
        assertThat(low.getPriority()).isEqualTo(NotificationPriority.LOW);

        // Test NORMAL
        Notification normal = Notification.builder().priority(NotificationPriority.NORMAL).build();
        assertThat(normal.getPriority()).isEqualTo(NotificationPriority.NORMAL);

        // Test HIGH
        Notification high = Notification.builder().priority(NotificationPriority.HIGH).build();
        assertThat(high.getPriority()).isEqualTo(NotificationPriority.HIGH);
    }

    @Test
    @DisplayName("Should return true when notification can be retried")
    void should_ReturnTrue_When_NotificationCanBeRetried() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.FAILED)
                .retryCount(1)
                .maxRetries(3)
                .build();

        // Act & Assert
        assertThat(notification.canRetry()).isTrue();
    }

    @Test
    @DisplayName("Should return false when max retries reached")
    void should_ReturnFalse_When_MaxRetriesReached() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.FAILED)
                .retryCount(3)
                .maxRetries(3)
                .build();

        // Act & Assert
        assertThat(notification.canRetry()).isFalse();
    }

    @Test
    @DisplayName("Should return false when status is not FAILED")
    void should_ReturnFalse_When_StatusIsNotFailed() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.SENT)
                .retryCount(1)
                .maxRetries(3)
                .build();

        // Act & Assert
        assertThat(notification.canRetry()).isFalse();
    }

    @Test
    @DisplayName("Should increment retry count")
    void should_IncrementRetryCount_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .retryCount(0)
                .build();

        // Act
        notification.incrementRetryCount();

        // Assert
        assertThat(notification.getRetryCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should mark notification as sent")
    void should_MarkAsSent_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.PENDING)
                .build();

        // Act
        notification.markAsSent();

        // Assert
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(notification.getSentAt()).isNotNull();
        assertThat(notification.getSentAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should mark notification as delivered")
    void should_MarkAsDelivered_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.SENT)
                .build();

        // Act
        notification.markAsDelivered();

        // Assert
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.DELIVERED);
        assertThat(notification.getDeliveredAt()).isNotNull();
    }

    @Test
    @DisplayName("Should mark notification as failed")
    void should_MarkAsFailed_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.PENDING)
                .build();

        // Act
        notification.markAsFailed("Connection timeout");

        // Assert
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getErrorMessage()).isEqualTo("Connection timeout");
        assertThat(notification.getFailedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should mark notification as cancelled")
    void should_MarkAsCancelled_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.PENDING)
                .build();

        // Act
        notification.markAsCancelled();

        // Assert
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.CANCELLED);
    }

    @Test
    @DisplayName("Should mark notification as read")
    void should_MarkAsRead_When_MethodCalled() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.DELIVERED)
                .build();

        // Act
        notification.markAsRead();

        // Assert
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(notification.getReadAt()).isNotNull();
    }

    @Test
    @DisplayName("Should return true when notification is pending")
    void should_ReturnTrue_When_NotificationIsPending() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.PENDING)
                .build();

        // Act & Assert
        assertThat(notification.isPending()).isTrue();
    }

    @Test
    @DisplayName("Should return false when notification is not pending")
    void should_ReturnFalse_When_NotificationIsNotPending() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.SENT)
                .build();

        // Act & Assert
        assertThat(notification.isPending()).isFalse();
    }

    @Test
    @DisplayName("Should return true when notification is sent")
    void should_ReturnTrue_When_NotificationIsSent() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.SENT)
                .build();

        // Act & Assert
        assertThat(notification.isSent()).isTrue();
    }

    @Test
    @DisplayName("Should return false when notification is not sent")
    void should_ReturnFalse_When_NotificationIsNotSent() {
        // Arrange
        Notification notification = Notification.builder()
                .status(NotificationStatus.PENDING)
                .build();

        // Act & Assert
        assertThat(notification.isSent()).isFalse();
    }

    @Test
    @DisplayName("Should return true when notification is scheduled")
    void should_ReturnTrue_When_NotificationIsScheduled() {
        // Arrange
        Notification notification = Notification.builder()
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .build();

        // Act & Assert
        assertThat(notification.isScheduled()).isTrue();
    }

    @Test
    @DisplayName("Should return false when notification is not scheduled")
    void should_ReturnFalse_When_NotificationIsNotScheduled() {
        // Arrange
        Notification notification = Notification.builder()
                .scheduledAt(null)
                .build();

        // Act & Assert
        assertThat(notification.isScheduled()).isFalse();
    }

    @Test
    @DisplayName("Should handle null parameters map")
    void should_HandleNullParameters_When_NotProvided() {
        // Arrange & Act
        Notification notification = Notification.builder()
                .parameters(null)
                .build();

        // Assert
        assertThat(notification.getParameters()).isNull();
    }

    @Test
    @DisplayName("Should handle empty parameters map")
    void should_HandleEmptyParameters_When_EmptyMapProvided() {
        // Arrange & Act
        Notification notification = Notification.builder()
                .parameters(new HashMap<>())
                .build();

        // Assert
        assertThat(notification.getParameters()).isEmpty();
    }

    @Test
    @DisplayName("Should generate notification ID on persist")
    void should_GenerateNotificationId_When_PrePersistCalled() {
        // Arrange
        Notification notification = new Notification();

        // Act
        notification.onPrePersist();

        // Assert
        assertThat(notification.getNotificationId()).isNotNull();
        assertThat(notification.getNotificationId()).startsWith("NOTIF-");
        assertThat(notification.getNotificationId()).hasSize(17); // NOTIF- + 12 digits
    }

    @Test
    @DisplayName("Should set default scheduled time on persist when null")
    void should_SetDefaultScheduledTime_When_PrePersistAndScheduledAtNull() {
        // Arrange
        Notification notification = new Notification();
        notification.setScheduledAt(null);

        // Act
        notification.onPrePersist();

        // Assert
        assertThat(notification.getScheduledAt()).isNotNull();
        assertThat(notification.getScheduledAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Should not override existing scheduled time on persist")
    void should_NotOverrideScheduledTime_When_PrePersistAndScheduledAtSet() {
        // Arrange
        LocalDateTime futureTime = LocalDateTime.now().plusHours(2);
        Notification notification = new Notification();
        notification.setScheduledAt(futureTime);

        // Act
        notification.onPrePersist();

        // Assert
        assertThat(notification.getScheduledAt()).isEqualTo(futureTime);
    }

    @Test
    @DisplayName("Should handle external notification ID")
    void should_HandleExternalId_When_Set() {
        // Arrange & Act
        Notification notification = Notification.builder()
                .externalId("EXT-12345")
                .build();

        // Assert
        assertThat(notification.getExternalId()).isEqualTo("EXT-12345");
    }

    @Test
    @DisplayName("Should handle null external ID")
    void should_HandleNullExternalId_When_NotSet() {
        // Arrange & Act
        Notification notification = Notification.builder()
                .externalId(null)
                .build();

        // Assert
        assertThat(notification.getExternalId()).isNull();
    }
}
