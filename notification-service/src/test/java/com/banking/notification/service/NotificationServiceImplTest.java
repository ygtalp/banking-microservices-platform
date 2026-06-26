package com.banking.notification.service;

import com.banking.notification.exception.NotificationDeliveryException;
import com.banking.notification.exception.NotificationNotFoundException;
import com.banking.notification.handler.NotificationHandler;
import com.banking.notification.model.*;
import com.banking.notification.repository.NotificationRepository;
import com.banking.notification.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService Unit Tests")
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private TemplateService templateService;

    @Mock
    private UserPreferenceService userPreferenceService;

    @Mock
    private Map<NotificationChannel, NotificationHandler> notificationHandlers;

    @Mock
    private NotificationHandler emailHandler;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private UserPreference userPreference;
    private NotificationTemplate template;
    private Notification notification;
    private Map<String, String> parameters;

    @BeforeEach
    void setUp() {
        parameters = new HashMap<>();
        parameters.put("userName", "John Doe");
        parameters.put("accountNumber", "ACC-123");

        userPreference = UserPreference.builder()
                .userId("USER-123")
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build();

        template = NotificationTemplate.builder()
                .templateCode("WELCOME_EMAIL")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Welcome {{userName}}")
                .bodyTemplate("Dear {{userName}}, your account {{accountNumber}} is ready.")
                .isActive(true)
                .build();

        notification = Notification.builder()
                .notificationId("NOTIF-123456789012")
                .userId("USER-123")
                .channel(NotificationChannel.EMAIL)
                .recipient("user@example.com")
                .subject("Welcome John Doe")
                .content("Dear John Doe, your account ACC-123 is ready.")
                .status(NotificationStatus.PENDING)
                .templateCode("WELCOME_EMAIL")
                .parameters(parameters)
                .build();
    }

    @Test
    @DisplayName("Should create notification successfully")
    void should_CreateNotification_When_ValidRequest() {
        // Arrange
        when(userPreferenceService.getUserPreference("USER-123")).thenReturn(userPreference);
        when(templateService.getTemplate("WELCOME_EMAIL")).thenReturn(template);
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        Notification result = notificationService.createNotification(
                "USER-123",
                "user@example.com",
                NotificationChannel.EMAIL,
                "WELCOME_EMAIL",
                parameters
        );

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo("USER-123");
        assertThat(result.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(result.getStatus()).isEqualTo(NotificationStatus.PENDING);
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should throw exception when channel is disabled")
    void should_ThrowException_When_ChannelDisabled() {
        // Arrange
        userPreference.setEmailEnabled(false);
        when(userPreferenceService.getUserPreference("USER-123")).thenReturn(userPreference);

        // Act & Assert
        assertThatThrownBy(() -> notificationService.createNotification(
                "USER-123",
                "user@example.com",
                NotificationChannel.EMAIL,
                "WELCOME_EMAIL",
                parameters
        ))
                .isInstanceOf(NotificationDeliveryException.class)
                .hasMessageContaining("Notification channel is disabled for user");

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should render template with parameters")
    void should_RenderTemplate_When_CreatingNotification() {
        // Arrange
        when(userPreferenceService.getUserPreference("USER-123")).thenReturn(userPreference);
        when(templateService.getTemplate("WELCOME_EMAIL")).thenReturn(template);
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        when(notificationRepository.save(captor.capture())).thenReturn(notification);

        // Act
        notificationService.createNotification(
                "USER-123",
                "user@example.com",
                NotificationChannel.EMAIL,
                "WELCOME_EMAIL",
                parameters
        );

        // Assert
        Notification captured = captor.getValue();
        assertThat(captured.getSubject()).isEqualTo("Welcome John Doe");
        assertThat(captured.getContent()).isEqualTo("Dear John Doe, your account ACC-123 is ready.");
    }

    @Test
    @DisplayName("Should send notification successfully")
    void should_SendNotification_When_ValidNotification() {
        // Arrange
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(emailHandler);
        when(emailHandler.send(notification)).thenReturn("EXT-123");
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        Notification result = notificationService.sendNotification(notification);

        // Assert
        assertThat(result).isNotNull();
        verify(emailHandler).send(notification);
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should mark notification as sent when delivery succeeds")
    void should_MarkAsSent_When_DeliverySucceeds() {
        // Arrange
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(emailHandler);
        when(emailHandler.send(notification)).thenReturn("EXT-123");
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        when(notificationRepository.save(captor.capture())).thenReturn(notification);

        // Act
        notificationService.sendNotification(notification);

        // Assert
        Notification captured = captor.getValue();
        assertThat(captured.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(captured.getExternalId()).isEqualTo("EXT-123");
        assertThat(captured.getSentAt()).isNotNull();
    }

    @Test
    @DisplayName("Should mark notification as failed when delivery fails")
    void should_MarkAsFailed_When_DeliveryFails() {
        // Arrange
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(emailHandler);
        when(emailHandler.send(notification)).thenThrow(new RuntimeException("Connection timeout"));
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        when(notificationRepository.save(captor.capture())).thenReturn(notification);

        // Act
        notificationService.sendNotification(notification);

        // Assert
        Notification captured = captor.getValue();
        assertThat(captured.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captured.getErrorMessage()).contains("Connection timeout");
        assertThat(captured.getFailedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw exception when handler not found")
    void should_ThrowException_When_HandlerNotFound() {
        // Arrange
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(null);
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        when(notificationRepository.save(captor.capture())).thenReturn(notification);

        // Act
        notificationService.sendNotification(notification);

        // Assert
        Notification captured = captor.getValue();
        assertThat(captured.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captured.getErrorMessage()).contains("No handler found for channel");
    }

    @Test
    @DisplayName("Should get notification by ID")
    void should_GetNotification_When_ValidId() {
        // Arrange
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));

        // Act
        Notification result = notificationService.getNotification("NOTIF-123456789012");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getNotificationId()).isEqualTo("NOTIF-123456789012");
        verify(notificationRepository).findByNotificationId("NOTIF-123456789012");
    }

    @Test
    @DisplayName("Should throw exception when notification not found")
    void should_ThrowException_When_NotificationNotFound() {
        // Arrange
        when(notificationRepository.findByNotificationId("INVALID"))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> notificationService.getNotification("INVALID"))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessageContaining("Notification not found");
    }

    @Test
    @DisplayName("Should get user notifications")
    void should_GetUserNotifications_When_ValidUserId() {
        // Arrange
        List<Notification> notifications = Arrays.asList(notification);
        when(notificationRepository.findByUserId("USER-123")).thenReturn(notifications);

        // Act
        List<Notification> result = notificationService.getUserNotifications("USER-123");

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo("USER-123");
        verify(notificationRepository).findByUserId("USER-123");
    }

    @Test
    @DisplayName("Should get user notifications paged")
    void should_GetUserNotificationsPaged_When_ValidRequest() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Notification> page = new PageImpl<>(Arrays.asList(notification));
        when(notificationRepository.findByUserId("USER-123", pageable)).thenReturn(page);

        // Act
        Page<Notification> result = notificationService.getUserNotificationsPaged("USER-123", pageable);

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getUserId()).isEqualTo("USER-123");
        verify(notificationRepository).findByUserId("USER-123", pageable);
    }

    @Test
    @DisplayName("Should get unread notifications")
    void should_GetUnreadNotifications_When_ValidUserId() {
        // Arrange
        List<Notification> unread = Arrays.asList(notification);
        when(notificationRepository.findUnreadInAppNotifications("USER-123")).thenReturn(unread);

        // Act
        List<Notification> result = notificationService.getUnreadNotifications("USER-123");

        // Assert
        assertThat(result).hasSize(1);
        verify(notificationRepository).findUnreadInAppNotifications("USER-123");
    }

    @Test
    @DisplayName("Should get unread count")
    void should_GetUnreadCount_When_ValidUserId() {
        // Arrange
        when(notificationRepository.countUnreadNotifications("USER-123")).thenReturn(5L);

        // Act
        Long count = notificationService.getUnreadCount("USER-123");

        // Assert
        assertThat(count).isEqualTo(5L);
        verify(notificationRepository).countUnreadNotifications("USER-123");
    }

    @Test
    @DisplayName("Should mark notification as read")
    void should_MarkAsRead_When_ValidNotificationId() {
        // Arrange
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        notificationService.markAsRead("NOTIF-123456789012");

        // Assert
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should mark notification as sent")
    void should_MarkAsSent_When_ValidNotificationId() {
        // Arrange
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        notificationService.markAsSent("NOTIF-123456789012");

        // Assert
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should mark notification as failed")
    void should_MarkAsFailed_When_ValidNotificationId() {
        // Arrange
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        notificationService.markAsFailed("NOTIF-123456789012", "Delivery failed");

        // Assert
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should retry failed notifications")
    void should_RetryFailedNotifications_When_RetryableExists() {
        // Arrange
        Notification failedNotification = Notification.builder()
                .notificationId("NOTIF-FAILED")
                .status(NotificationStatus.FAILED)
                .retryCount(1)
                .maxRetries(3)
                .channel(NotificationChannel.EMAIL)
                .build();

        when(notificationRepository.findRetryableNotifications(NotificationStatus.FAILED))
                .thenReturn(Arrays.asList(failedNotification));
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(emailHandler);
        when(emailHandler.send(any(Notification.class))).thenReturn("EXT-123");
        when(notificationRepository.save(any(Notification.class))).thenReturn(failedNotification);

        // Act
        notificationService.retryFailedNotifications();

        // Assert
        verify(notificationRepository).findRetryableNotifications(NotificationStatus.FAILED);
        verify(notificationRepository, atLeastOnce()).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should not retry when max retries reached")
    void should_NotRetry_When_MaxRetriesReached() {
        // Arrange
        Notification failedNotification = Notification.builder()
                .notificationId("NOTIF-MAX-RETRY")
                .status(NotificationStatus.FAILED)
                .retryCount(3)
                .maxRetries(3)
                .channel(NotificationChannel.EMAIL)
                .build();

        when(notificationRepository.findRetryableNotifications(NotificationStatus.FAILED))
                .thenReturn(Arrays.asList(failedNotification));

        // Act
        notificationService.retryFailedNotifications();

        // Assert
        verify(notificationRepository).findRetryableNotifications(NotificationStatus.FAILED);
        verify(emailHandler, never()).send(any(Notification.class));
    }

    @Test
    @DisplayName("Should process scheduled notifications")
    void should_ProcessScheduledNotifications_When_TimeReached() {
        // Arrange
        Notification scheduled = Notification.builder()
                .notificationId("NOTIF-SCHEDULED")
                .status(NotificationStatus.PENDING)
                .scheduledAt(LocalDateTime.now().minusMinutes(5))
                .channel(NotificationChannel.EMAIL)
                .build();

        when(notificationRepository.findScheduledNotifications(
                eq(NotificationStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Arrays.asList(scheduled));
        when(notificationHandlers.get(NotificationChannel.EMAIL)).thenReturn(emailHandler);
        when(emailHandler.send(any(Notification.class))).thenReturn("EXT-123");
        when(notificationRepository.save(any(Notification.class))).thenReturn(scheduled);

        // Act
        notificationService.processScheduledNotifications();

        // Assert
        verify(notificationRepository).findScheduledNotifications(
                eq(NotificationStatus.PENDING),
                any(LocalDateTime.class)
        );
        verify(emailHandler).send(any(Notification.class));
    }

    @Test
    @DisplayName("Should cancel pending notification")
    void should_CancelNotification_When_StatusIsPending() {
        // Arrange
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        notificationService.cancelNotification("NOTIF-123456789012");

        // Assert
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should throw exception when cancelling non-pending notification")
    void should_ThrowException_When_CancellingNonPendingNotification() {
        // Arrange
        notification.setStatus(NotificationStatus.SENT);
        when(notificationRepository.findByNotificationId("NOTIF-123456789012"))
                .thenReturn(Optional.of(notification));

        // Act & Assert
        assertThatThrownBy(() -> notificationService.cancelNotification("NOTIF-123456789012"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot cancel notification with status");
    }
}
