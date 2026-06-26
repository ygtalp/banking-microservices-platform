package com.banking.notification.repository;

import com.banking.notification.model.UserPreference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import com.banking.notification.config.JpaAuditingConfig;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("UserPreferenceRepository Database Tests")
class UserPreferenceRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("user_preference_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private UserPreferenceRepository preferenceRepository;

    private UserPreference user1Preference;
    private UserPreference user2Preference;
    private UserPreference user3Preference;

    @BeforeEach
    void setUp() {
        preferenceRepository.deleteAll();

        user1Preference = UserPreference.builder()
                .userId("USER-123")
                .email("user1@example.com")
                .phoneNumber("+31612345678")
                .deviceToken("device-token-1")
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .accountNotificationsEnabled(true)
                .transferNotificationsEnabled(true)
                .securityNotificationsEnabled(true)
                .marketingNotificationsEnabled(false)
                .language("en")
                .timezone("Europe/Amsterdam")
                .build();

        user2Preference = UserPreference.builder()
                .userId("USER-456")
                .email("user2@example.com")
                .phoneNumber("+31687654321")
                .emailEnabled(true)
                .smsEnabled(false)
                .pushEnabled(false)
                .inAppEnabled(true)
                .language("nl")
                .timezone("Europe/Amsterdam")
                .build();

        user3Preference = UserPreference.builder()
                .userId("USER-789")
                .email("user3@example.com")
                .emailEnabled(false)
                .smsEnabled(false)
                .pushEnabled(false)
                .inAppEnabled(false)
                .build();

        preferenceRepository.saveAll(Arrays.asList(user1Preference, user2Preference, user3Preference));
    }

    @Test
    @DisplayName("Should save user preference successfully")
    void should_SavePreference_When_ValidEntity() {
        // Arrange
        UserPreference newPreference = UserPreference.builder()
                .userId("USER-NEW")
                .email("new@example.com")
                .phoneNumber("+31611111111")
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(false)
                .inAppEnabled(true)
                .language("en")
                .timezone("UTC")
                .build();

        // Act
        UserPreference saved = preferenceRepository.save(newPreference);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUserId()).isEqualTo("USER-NEW");
    }

    @Test
    @DisplayName("Should find preference by user ID")
    void should_FindPreference_When_UserIdProvided() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByUserId("USER-123");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("user1@example.com");
    }

    @Test
    @DisplayName("Should return empty when user ID not found")
    void should_ReturnEmpty_When_UserIdNotFound() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByUserId("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find preference by email")
    void should_FindPreference_When_EmailProvided() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByEmail("user1@example.com");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getUserId()).isEqualTo("USER-123");
    }

    @Test
    @DisplayName("Should return empty when email not found")
    void should_ReturnEmpty_When_EmailNotFound() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByEmail("invalid@example.com");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find preference by phone number")
    void should_FindPreference_When_PhoneNumberProvided() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByPhoneNumber("+31612345678");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getUserId()).isEqualTo("USER-123");
    }

    @Test
    @DisplayName("Should return empty when phone number not found")
    void should_ReturnEmpty_When_PhoneNumberNotFound() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByPhoneNumber("+31699999999");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find users with email enabled")
    void should_FindUsers_When_EmailEnabled() {
        // Act
        List<UserPreference> emailUsers = preferenceRepository.findUsersWithEmailEnabled();

        // Assert
        assertThat(emailUsers).hasSize(2); // user1 and user2
        assertThat(emailUsers).extracting("emailEnabled")
                .containsOnly(true);
    }

    @Test
    @DisplayName("Should find users with SMS enabled")
    void should_FindUsers_When_SmsEnabled() {
        // Act
        List<UserPreference> smsUsers = preferenceRepository.findUsersWithSmsEnabled();

        // Assert
        assertThat(smsUsers).hasSize(1); // Only user1
        assertThat(smsUsers.get(0).getUserId()).isEqualTo("USER-123");
    }

    @Test
    @DisplayName("Should find users with push enabled")
    void should_FindUsers_When_PushEnabled() {
        // Act
        List<UserPreference> pushUsers = preferenceRepository.findUsersWithPushEnabled();

        // Assert
        assertThat(pushUsers).hasSize(1); // Only user1
        assertThat(pushUsers.get(0).getUserId()).isEqualTo("USER-123");
    }

    @Test
    @DisplayName("Should find user by ID with email enabled")
    void should_FindUser_When_UserIdWithEmailEnabled() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByUserIdWithEmailEnabled("USER-123");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getEmailEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should not find user when email disabled")
    void should_NotFindUser_When_EmailDisabled() {
        // Act
        Optional<UserPreference> found = preferenceRepository.findByUserIdWithEmailEnabled("USER-789");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should check if preference exists by user ID")
    void should_ReturnTrue_When_UserIdExists() {
        // Act
        boolean exists = preferenceRepository.existsByUserId("USER-123");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when user ID does not exist")
    void should_ReturnFalse_When_UserIdNotExists() {
        // Act
        boolean exists = preferenceRepository.existsByUserId("INVALID");

        // Assert
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should update preference successfully")
    void should_UpdatePreference_When_Modified() {
        // Arrange
        UserPreference preference = preferenceRepository.findByUserId("USER-123").orElseThrow();
        preference.setEmailEnabled(false);
        preference.setMarketingNotificationsEnabled(true);

        // Act
        preferenceRepository.save(preference);
        UserPreference updated = preferenceRepository.findByUserId("USER-123").orElseThrow();

        // Assert
        assertThat(updated.getEmailEnabled()).isFalse();
        assertThat(updated.getMarketingNotificationsEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should delete preference successfully")
    void should_DeletePreference_When_Requested() {
        // Arrange
        UserPreference preference = preferenceRepository.findByUserId("USER-789").orElseThrow();

        // Act
        preferenceRepository.delete(preference);
        Optional<UserPreference> found = preferenceRepository.findByUserId("USER-789");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all preferences")
    void should_CountPreferences_When_Called() {
        // Act
        long count = preferenceRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all preferences")
    void should_FindAllPreferences_When_Called() {
        // Act
        List<UserPreference> all = preferenceRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle preference with all channels enabled")
    void should_HandleAllChannelsEnabled_When_Saved() {
        // Arrange
        UserPreference allEnabled = UserPreference.builder()
                .userId("USER-ALL")
                .email("all@example.com")
                .phoneNumber("+31600000000")
                .deviceToken("all-device-token")
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build();

        // Act
        UserPreference saved = preferenceRepository.save(allEnabled);
        UserPreference found = preferenceRepository.findByUserId("USER-ALL").orElseThrow();

        // Assert
        assertThat(found.getEmailEnabled()).isTrue();
        assertThat(found.getSmsEnabled()).isTrue();
        assertThat(found.getPushEnabled()).isTrue();
        assertThat(found.getInAppEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should handle preference with all channels disabled")
    void should_HandleAllChannelsDisabled_When_Saved() {
        // Arrange
        UserPreference allDisabled = UserPreference.builder()
                .userId("USER-NONE")
                .email("none@example.com")
                .emailEnabled(false)
                .smsEnabled(false)
                .pushEnabled(false)
                .inAppEnabled(false)
                .build();

        // Act
        UserPreference saved = preferenceRepository.save(allDisabled);
        UserPreference found = preferenceRepository.findByUserId("USER-NONE").orElseThrow();

        // Assert
        assertThat(found.getEmailEnabled()).isFalse();
        assertThat(found.getSmsEnabled()).isFalse();
        assertThat(found.getPushEnabled()).isFalse();
        assertThat(found.getInAppEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should handle preference with all notification types enabled")
    void should_HandleAllTypesEnabled_When_Saved() {
        // Arrange
        UserPreference allTypes = UserPreference.builder()
                .userId("USER-TYPES")
                .email("types@example.com")
                .accountNotificationsEnabled(true)
                .transferNotificationsEnabled(true)
                .securityNotificationsEnabled(true)
                .marketingNotificationsEnabled(true)
                .build();

        // Act
        UserPreference saved = preferenceRepository.save(allTypes);
        UserPreference found = preferenceRepository.findByUserId("USER-TYPES").orElseThrow();

        // Assert
        assertThat(found.getAccountNotificationsEnabled()).isTrue();
        assertThat(found.getTransferNotificationsEnabled()).isTrue();
        assertThat(found.getSecurityNotificationsEnabled()).isTrue();
        assertThat(found.getMarketingNotificationsEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should handle null phone number and device token")
    void should_HandleNullContactInfo_When_Saved() {
        // Arrange
        UserPreference minimal = UserPreference.builder()
                .userId("USER-MINIMAL")
                .email("minimal@example.com")
                .phoneNumber(null)
                .deviceToken(null)
                .emailEnabled(true)
                .build();

        // Act
        UserPreference saved = preferenceRepository.save(minimal);
        UserPreference found = preferenceRepository.findByUserId("USER-MINIMAL").orElseThrow();

        // Assert
        assertThat(found.getPhoneNumber()).isNull();
        assertThat(found.getDeviceToken()).isNull();
    }

    @Test
    @DisplayName("Should handle different languages")
    void should_HandleDifferentLanguages_When_Saved() {
        // Arrange
        UserPreference dutch = UserPreference.builder()
                .userId("USER-NL")
                .email("nl@example.com")
                .language("nl")
                .timezone("Europe/Amsterdam")
                .build();

        // Act
        preferenceRepository.save(dutch);
        UserPreference found = preferenceRepository.findByUserId("USER-NL").orElseThrow();

        // Assert
        assertThat(found.getLanguage()).isEqualTo("nl");
    }

    @Test
    @DisplayName("Should handle different timezones")
    void should_HandleDifferentTimezones_When_Saved() {
        // Arrange
        UserPreference utc = UserPreference.builder()
                .userId("USER-UTC")
                .email("utc@example.com")
                .timezone("UTC")
                .build();

        // Act
        preferenceRepository.save(utc);
        UserPreference found = preferenceRepository.findByUserId("USER-UTC").orElseThrow();

        // Assert
        assertThat(found.getTimezone()).isEqualTo("UTC");
    }
}
