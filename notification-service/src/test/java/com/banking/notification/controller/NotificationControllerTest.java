package com.banking.notification.controller;

import com.banking.notification.config.JpaAuditingConfig;
import com.banking.notification.dto.ApiResponse;
import com.banking.notification.model.*;
import com.banking.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = NotificationController.class,
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = JpaAuditingConfig.class
    )
)
@DisplayName("NotificationController Integration Tests")
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private com.banking.notification.service.TokenBlacklistService tokenBlacklistService;

    @MockBean
    private com.banking.notification.security.JwtTokenProvider jwtTokenProvider;

    @MockBean
    private com.banking.notification.security.JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @MockBean
    private com.banking.notification.security.JwtConfig jwtConfig;

    private Notification notification;
    private Map<String, String> parameters;

    @BeforeEach
    void setUp() {
        parameters = new HashMap<>();
        parameters.put("userName", "John Doe");
        parameters.put("accountNumber", "ACC-123");

        notification = Notification.builder()
                .notificationId("NOTIF-123456789012")
                .userId("USER-123")
                .channel(NotificationChannel.EMAIL)
                .recipient("user@example.com")
                .subject("Welcome")
                .content("Welcome to our banking platform")
                .status(NotificationStatus.SENT)
                .priority(NotificationPriority.NORMAL)
                .templateCode("WELCOME_EMAIL")
                .parameters(parameters)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockUser
    @DisplayName("Should send notification successfully")
    void should_SendNotification_When_ValidRequest() throws Exception {
        // Arrange
        when(notificationService.createNotification(
                anyString(), anyString(), any(NotificationChannel.class), anyString(), anyMap()
        )).thenReturn(notification);
        when(notificationService.sendNotification(any(Notification.class))).thenReturn(notification);

        String requestJson = """
                {
                    "userId": "USER-123",
                    "recipient": "user@example.com",
                    "channel": "EMAIL",
                    "templateCode": "WELCOME_EMAIL",
                    "parameters": {
                        "userName": "John Doe",
                        "accountNumber": "ACC-123"
                    }
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.notificationId").value("NOTIF-123456789012"))
                .andExpect(jsonPath("$.data.status").value("SENT"));

        verify(notificationService).createNotification(
                anyString(), anyString(), any(NotificationChannel.class), anyString(), anyMap()
        );
        verify(notificationService).sendNotification(any(Notification.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get notification by ID")
    void should_GetNotification_When_ValidId() throws Exception {
        // Arrange
        when(notificationService.getNotification("NOTIF-123456789012")).thenReturn(notification);

        // Act & Assert
        mockMvc.perform(get("/notifications/NOTIF-123456789012")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.notificationId").value("NOTIF-123456789012"))
                .andExpect(jsonPath("$.data.userId").value("USER-123"));

        verify(notificationService).getNotification("NOTIF-123456789012");
    }

    @Test
    @WithMockUser
    @DisplayName("Should get user notifications paged")
    void should_GetUserNotifications_When_ValidUserId() throws Exception {
        // Arrange
        List<Notification> notifications = Arrays.asList(notification);
        when(notificationService.getUserNotificationsPaged(eq("USER-123"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(notifications));

        // Act & Assert
        mockMvc.perform(get("/notifications/user/USER-123")
                        .with(csrf())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].notificationId").value("NOTIF-123456789012"));

        verify(notificationService).getUserNotificationsPaged(eq("USER-123"), any(PageRequest.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Should get unread notifications")
    void should_GetUnreadNotifications_When_ValidUserId() throws Exception {
        // Arrange
        when(notificationService.getUnreadNotifications("USER-123"))
                .thenReturn(Arrays.asList(notification));

        // Act & Assert
        mockMvc.perform(get("/notifications/user/USER-123/unread")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].notificationId").value("NOTIF-123456789012"));

        verify(notificationService).getUnreadNotifications("USER-123");
    }

    @Test
    @WithMockUser
    @DisplayName("Should get unread count")
    void should_GetUnreadCount_When_ValidUserId() throws Exception {
        // Arrange
        when(notificationService.getUnreadCount("USER-123")).thenReturn(5L);

        // Act & Assert
        mockMvc.perform(get("/notifications/user/USER-123/unread/count")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(5));

        verify(notificationService).getUnreadCount("USER-123");
    }

    @Test
    @WithMockUser
    @DisplayName("Should mark notification as read")
    void should_MarkAsRead_When_ValidNotificationId() throws Exception {
        // Arrange
        doNothing().when(notificationService).markAsRead("NOTIF-123456789012");

        // Act & Assert
        mockMvc.perform(put("/notifications/NOTIF-123456789012/read")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Notification marked as read"));

        verify(notificationService).markAsRead("NOTIF-123456789012");
    }

    @Test
    @WithMockUser
    @DisplayName("Should cancel notification")
    void should_CancelNotification_When_ValidNotificationId() throws Exception {
        // Arrange
        doNothing().when(notificationService).cancelNotification("NOTIF-123456789012");

        // Act & Assert
        mockMvc.perform(delete("/notifications/NOTIF-123456789012")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Notification cancelled"));

        verify(notificationService).cancelNotification("NOTIF-123456789012");
    }

    @Test
    @DisplayName("Should return 401 when not authenticated")
    void should_Return401_When_NotAuthenticated() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/notifications/NOTIF-123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("Should handle invalid notification ID")
    void should_HandleInvalidId_When_NotificationNotFound() throws Exception {
        // Arrange
        when(notificationService.getNotification("INVALID"))
                .thenThrow(new com.banking.notification.exception.NotificationNotFoundException("Notification not found"));

        // Act & Assert
        mockMvc.perform(get("/notifications/INVALID")
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(notificationService).getNotification("INVALID");
    }

    @Test
    @WithMockUser
    @DisplayName("Should handle missing required fields")
    void should_HandleMissingFields_When_InvalidRequest() throws Exception {
        // Arrange
        String invalidRequestJson = """
                {
                    "userId": "USER-123"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequestJson))
                .andExpect(status().isBadRequest());

        verify(notificationService, never()).createNotification(
                anyString(), anyString(), any(NotificationChannel.class), anyString(), anyMap()
        );
    }
}
