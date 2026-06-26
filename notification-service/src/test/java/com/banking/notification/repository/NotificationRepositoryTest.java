package com.banking.notification.repository;

import com.banking.notification.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import com.banking.notification.config.JpaAuditingConfig;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("NotificationRepository Database Tests")
class NotificationRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("notification_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EntityManager entityManager;

    private Notification emailNotification;
    private Notification smsNotification;
    private Notification inAppNotification;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();

        emailNotification = Notification.builder()
                .userId("USER-123")
                .channel(NotificationChannel.EMAIL)
                .recipient("user@example.com")
                .subject("Welcome Email")
                .content("Welcome to our platform")
                .status(NotificationStatus.SENT)
                .priority(NotificationPriority.NORMAL)
                .build();

        smsNotification = Notification.builder()
                .userId("USER-123")
                .channel(NotificationChannel.SMS)
                .recipient("+31612345678")
                .subject("SMS Alert")
                .content("Your transfer is completed")
                .status(NotificationStatus.PENDING)
                .priority(NotificationPriority.HIGH)
                .scheduledAt(LocalDateTime.now().plusDays(30))
                .build();

        inAppNotification = Notification.builder()
                .userId("USER-456")
                .channel(NotificationChannel.IN_APP)
                .recipient("USER-456")
                .subject("In-App Message")
                .content("You have a new message")
                .status(NotificationStatus.DELIVERED)
                .priority(NotificationPriority.LOW)
                .build();

        notificationRepository.saveAll(Arrays.asList(emailNotification, smsNotification, inAppNotification));
    }

    @Test
    @DisplayName("Should save notification successfully")
    void should_SaveNotification_When_ValidEntity() {
        // Arrange
        Notification newNotification = Notification.builder()
                .userId("USER-NEW")
                .channel(NotificationChannel.PUSH)
                .recipient("device-token-123")
                .subject("Push Notification")
                .content("New update available")
                .status(NotificationStatus.PENDING)
                .priority(NotificationPriority.NORMAL)
                .build();

        // Act
        Notification saved = notificationRepository.save(newNotification);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUserId()).isEqualTo("USER-NEW");
        assertThat(saved.getChannel()).isEqualTo(NotificationChannel.PUSH);
    }

    @Test
    @DisplayName("Should find notification by notification ID")
    void should_FindNotification_When_NotificationIdProvided() {
        // Arrange
        emailNotification.setNotificationId("NOTIF-123456789012");
        notificationRepository.save(emailNotification);

        // Act
        Optional<Notification> found = notificationRepository.findByNotificationId("NOTIF-123456789012");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getNotificationId()).isEqualTo("NOTIF-123456789012");
    }

    @Test
    @DisplayName("Should return empty when notification ID not found")
    void should_ReturnEmpty_When_NotificationIdNotFound() {
        // Act
        Optional<Notification> found = notificationRepository.findByNotificationId("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find notifications by user ID")
    void should_FindNotifications_When_UserIdProvided() {
        // Act
        List<Notification> notifications = notificationRepository.findByUserId("USER-123");

        // Assert
        assertThat(notifications).hasSize(2);
        assertThat(notifications).extracting("userId")
                .containsOnly("USER-123");
    }

    @Test
    @DisplayName("Should find notifications by user ID paged")
    void should_FindNotificationsPaged_When_UserIdProvided() {
        // Act
        Page<Notification> page = notificationRepository.findByUserId("USER-123", PageRequest.of(0, 10));

        // Assert
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should find notifications by status")
    void should_FindNotifications_When_StatusProvided() {
        // Act
        List<Notification> pending = notificationRepository.findByStatus(NotificationStatus.PENDING);

        // Assert
        assertThat(pending).hasSize(1);
        assertThat(pending.get(0).getStatus()).isEqualTo(NotificationStatus.PENDING);
    }

    @Test
    @DisplayName("Should find notifications by user ID and status")
    void should_FindNotifications_When_UserIdAndStatusProvided() {
        // Act
        Page<Notification> page = notificationRepository.findByUserIdAndStatus(
                "USER-123",
                NotificationStatus.SENT,
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("Should find notifications by channel")
    void should_FindNotifications_When_ChannelProvided() {
        // Act
        List<Notification> emails = notificationRepository.findByChannel(NotificationChannel.EMAIL);

        // Assert
        assertThat(emails).hasSize(1);
        assertThat(emails.get(0).getChannel()).isEqualTo(NotificationChannel.EMAIL);
    }

    @Test
    @DisplayName("Should find notifications by user ID and channel")
    void should_FindNotifications_When_UserIdAndChannelProvided() {
        // Act
        Page<Notification> page = notificationRepository.findByUserIdAndChannel(
                "USER-123",
                NotificationChannel.EMAIL,
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getChannel()).isEqualTo(NotificationChannel.EMAIL);
    }

    @Test
    @DisplayName("Should find retryable notifications")
    void should_FindRetryableNotifications_When_FailedWithRetries() {
        // Arrange
        Notification failed = Notification.builder()
                .userId("USER-RETRY")
                .channel(NotificationChannel.EMAIL)
                .recipient("retry@example.com")
                .content("Retry test content")
                .status(NotificationStatus.FAILED)
                .retryCount(1)
                .maxRetries(3)
                .build();
        notificationRepository.save(failed);

        // Act
        List<Notification> retryable = notificationRepository.findRetryableNotifications(NotificationStatus.FAILED);

        // Assert
        assertThat(retryable).hasSize(1);
        assertThat(retryable.get(0).getRetryCount()).isLessThan(retryable.get(0).getMaxRetries());
    }

    @Test
    @DisplayName("Should not find notifications when max retries reached")
    void should_NotFindNotifications_When_MaxRetriesReached() {
        // Arrange
        Notification maxRetried = Notification.builder()
                .userId("USER-MAX")
                .channel(NotificationChannel.EMAIL)
                .recipient("max@example.com")
                .content("Max retry test content")
                .status(NotificationStatus.FAILED)
                .retryCount(3)
                .maxRetries(3)
                .build();
        notificationRepository.save(maxRetried);

        // Act
        List<Notification> retryable = notificationRepository.findRetryableNotifications(NotificationStatus.FAILED);

        // Assert
        assertThat(retryable).isEmpty();
    }

    @Test
    @DisplayName("Should find scheduled notifications")
    void should_FindScheduledNotifications_When_TimeReached() {
        // Arrange
        Notification scheduled = Notification.builder()
                .userId("USER-SCHEDULED")
                .channel(NotificationChannel.EMAIL)
                .recipient("scheduled@example.com")
                .content("Scheduled test content")
                .status(NotificationStatus.PENDING)
                .scheduledAt(LocalDateTime.now().minusMinutes(5))
                .build();
        notificationRepository.save(scheduled);

        // Act
        List<Notification> scheduledNotifications = notificationRepository.findScheduledNotifications(
                NotificationStatus.PENDING,
                LocalDateTime.now()
        );

        // Assert
        assertThat(scheduledNotifications).hasSize(1);
        assertThat(scheduledNotifications.get(0).getScheduledAt()).isBefore(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should not find scheduled notifications when time not reached")
    void should_NotFindScheduledNotifications_When_TimeNotReached() {
        // Arrange
        Notification futureScheduled = Notification.builder()
                .userId("USER-FUTURE")
                .channel(NotificationChannel.EMAIL)
                .recipient("future@example.com")
                .content("Future scheduled test content")
                .status(NotificationStatus.PENDING)
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .build();
        notificationRepository.save(futureScheduled);

        // Act
        List<Notification> scheduledNotifications = notificationRepository.findScheduledNotifications(
                NotificationStatus.PENDING,
                LocalDateTime.now()
        );

        // Assert
        assertThat(scheduledNotifications).isEmpty();
    }

    @Test
    @DisplayName("Should find unread in-app notifications")
    void should_FindUnreadInAppNotifications_When_UserIdProvided() {
        // Arrange
        Notification unread = Notification.builder()
                .userId("USER-UNREAD")
                .channel(NotificationChannel.IN_APP)
                .recipient("USER-UNREAD")
                .content("Unread test content")
                .status(NotificationStatus.DELIVERED)
                .readAt(null)
                .build();
        notificationRepository.save(unread);

        // Act
        List<Notification> unreadNotifications = notificationRepository.findUnreadInAppNotifications("USER-UNREAD");

        // Assert
        assertThat(unreadNotifications).hasSize(1);
        assertThat(unreadNotifications.get(0).getReadAt()).isNull();
    }

    @Test
    @DisplayName("Should count unread notifications")
    void should_CountUnreadNotifications_When_UserIdProvided() {
        // Arrange
        Notification unread1 = Notification.builder()
                .userId("USER-COUNT")
                .channel(NotificationChannel.IN_APP)
                .recipient("USER-COUNT")
                .content("Unread count test content 1")
                .readAt(null)
                .build();
        Notification unread2 = Notification.builder()
                .userId("USER-COUNT")
                .channel(NotificationChannel.IN_APP)
                .recipient("USER-COUNT")
                .content("Unread count test content 2")
                .readAt(null)
                .build();
        notificationRepository.saveAll(Arrays.asList(unread1, unread2));

        // Act
        Long count = notificationRepository.countUnreadNotifications("USER-COUNT");

        // Assert
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Should find notifications between dates")
    void should_FindNotifications_When_DateRangeProvided() {
        // Arrange
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(1);

        // Act
        List<Notification> notifications = notificationRepository.findNotificationsBetweenDates(start, end);

        // Assert
        assertThat(notifications).hasSize(3); // All our test notifications
    }

    @Test
    @DisplayName("Should count notifications by status since date")
    void should_CountByStatus_When_DateProvided() {
        // Arrange
        LocalDateTime since = LocalDateTime.now().minusHours(1);

        // Act
        Long count = notificationRepository.countByStatusSince(NotificationStatus.SENT, since);

        // Assert
        assertThat(count).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("Should delete notifications before date")
    void should_DeleteNotifications_When_BeforeDateProvided() {
        // Arrange
        Notification oldNotification = Notification.builder()
                .userId("USER-OLD")
                .channel(NotificationChannel.EMAIL)
                .recipient("old@example.com")
                .content("Old test content")
                .build();
        notificationRepository.save(oldNotification);
        notificationRepository.flush();

        // Use native query to set createdAt to 30 days ago (bypassing @CreatedDate auditing)
        entityManager.createNativeQuery("UPDATE notifications SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", LocalDateTime.now().minusDays(30))
                .setParameter("id", oldNotification.getId())
                .executeUpdate();
        entityManager.flush();
        entityManager.clear();

        long beforeCount = notificationRepository.count();

        // Act
        notificationRepository.deleteByCreatedAtBefore(LocalDateTime.now().minusDays(15));
        notificationRepository.flush();

        // Assert
        long afterCount = notificationRepository.count();
        assertThat(afterCount).isLessThan(beforeCount);
    }

    @Test
    @DisplayName("Should handle notification with parameters")
    void should_SaveNotificationWithParameters_When_ParametersProvided() {
        // Arrange
        HashMap<String, String> params = new HashMap<>();
        params.put("amount", "1000.00");
        params.put("account", "ACC-123");

        Notification withParams = Notification.builder()
                .userId("USER-PARAMS")
                .channel(NotificationChannel.EMAIL)
                .recipient("params@example.com")
                .content("Parameters test content")
                .parameters(params)
                .build();

        // Act
        Notification saved = notificationRepository.save(withParams);
        Notification found = notificationRepository.findById(saved.getId()).orElseThrow();

        // Assert
        assertThat(found.getParameters()).hasSize(2);
        assertThat(found.getParameters().get("amount")).isEqualTo("1000.00");
    }

    @Test
    @DisplayName("Should update notification successfully")
    void should_UpdateNotification_When_StatusChanged() {
        // Arrange
        Notification notification = notificationRepository.findByUserId("USER-123").get(0);
        notification.setStatus(NotificationStatus.DELIVERED);
        notification.setDeliveredAt(LocalDateTime.now());

        // Act
        notificationRepository.save(notification);
        Notification updated = notificationRepository.findById(notification.getId()).orElseThrow();

        // Assert
        assertThat(updated.getStatus()).isEqualTo(NotificationStatus.DELIVERED);
        assertThat(updated.getDeliveredAt()).isNotNull();
    }
}
