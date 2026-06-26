package com.banking.notification.repository;

import com.banking.notification.model.NotificationChannel;
import com.banking.notification.model.NotificationTemplate;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@DisplayName("NotificationTemplateRepository Database Tests")
class NotificationTemplateRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("notification_template_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private NotificationTemplateRepository templateRepository;

    private NotificationTemplate emailTemplate;
    private NotificationTemplate smsTemplate;
    private NotificationTemplate inactiveTemplate;

    @BeforeEach
    void setUp() {
        templateRepository.deleteAll();

        emailTemplate = NotificationTemplate.builder()
                .templateCode("WELCOME_EMAIL")
                .templateName("Welcome Email")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Welcome {{userName}}")
                .bodyTemplate("Dear {{userName}}, welcome to our platform.")
                .variables(new ArrayList<>(Arrays.asList("userName")))
                .isActive(true)
                .language("en")
                .build();

        smsTemplate = NotificationTemplate.builder()
                .templateCode("TRANSFER_SMS")
                .templateName("Transfer SMS")
                .channel(NotificationChannel.SMS)
                .subjectTemplate("Transfer Alert")
                .bodyTemplate("Your transfer of {{amount}} has been completed.")
                .variables(new ArrayList<>(Arrays.asList("amount")))
                .isActive(true)
                .language("en")
                .build();

        inactiveTemplate = NotificationTemplate.builder()
                .templateCode("OLD_TEMPLATE")
                .templateName("Old Template")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Old Subject")
                .bodyTemplate("Old body content")
                .isActive(false)
                .language("en")
                .build();

        templateRepository.saveAll(Arrays.asList(emailTemplate, smsTemplate, inactiveTemplate));
    }

    @Test
    @DisplayName("Should save template successfully")
    void should_SaveTemplate_When_ValidEntity() {
        // Arrange
        NotificationTemplate newTemplate = NotificationTemplate.builder()
                .templateCode("NEW_TEMPLATE")
                .templateName("New Template")
                .channel(NotificationChannel.PUSH)
                .subjectTemplate("New Notification")
                .bodyTemplate("You have a new notification about {{topic}}")
                .variables(new ArrayList<>(Arrays.asList("topic")))
                .isActive(true)
                .language("en")
                .build();

        // Act
        NotificationTemplate saved = templateRepository.save(newTemplate);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTemplateCode()).isEqualTo("NEW_TEMPLATE");
    }

    @Test
    @DisplayName("Should find template by template code")
    void should_FindTemplate_When_TemplateCodeProvided() {
        // Act
        Optional<NotificationTemplate> found = templateRepository.findByTemplateCode("WELCOME_EMAIL");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getTemplateName()).isEqualTo("Welcome Email");
    }

    @Test
    @DisplayName("Should return empty when template code not found")
    void should_ReturnEmpty_When_TemplateCodeNotFound() {
        // Act
        Optional<NotificationTemplate> found = templateRepository.findByTemplateCode("INVALID");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find templates by channel")
    void should_FindTemplates_When_ChannelProvided() {
        // Act
        List<NotificationTemplate> emailTemplates = templateRepository.findByChannel(NotificationChannel.EMAIL);

        // Assert
        assertThat(emailTemplates).hasSize(2); // emailTemplate and inactiveTemplate
        assertThat(emailTemplates).extracting("channel")
                .containsOnly(NotificationChannel.EMAIL);
    }

    @Test
    @DisplayName("Should find templates by active status")
    void should_FindTemplates_When_IsActiveProvided() {
        // Act
        List<NotificationTemplate> activeTemplates = templateRepository.findByIsActive(true);

        // Assert
        assertThat(activeTemplates).hasSize(2); // emailTemplate and smsTemplate
        assertThat(activeTemplates).extracting("isActive")
                .containsOnly(true);
    }

    @Test
    @DisplayName("Should find inactive templates")
    void should_FindInactiveTemplates_When_IsActiveFalse() {
        // Act
        List<NotificationTemplate> inactiveTemplates = templateRepository.findByIsActive(false);

        // Assert
        assertThat(inactiveTemplates).hasSize(1);
        assertThat(inactiveTemplates.get(0).getTemplateCode()).isEqualTo("OLD_TEMPLATE");
    }

    @Test
    @DisplayName("Should find active templates by channel")
    void should_FindActiveTemplates_When_ChannelProvided() {
        // Act
        List<NotificationTemplate> activeEmailTemplates = templateRepository
                .findActiveTemplatesByChannel(NotificationChannel.EMAIL);

        // Assert
        assertThat(activeEmailTemplates).hasSize(1);
        assertThat(activeEmailTemplates.get(0).getTemplateCode()).isEqualTo("WELCOME_EMAIL");
    }

    @Test
    @DisplayName("Should find active template by code")
    void should_FindActiveTemplate_When_TemplateCodeProvided() {
        // Act
        Optional<NotificationTemplate> found = templateRepository.findActiveTemplateByCode("WELCOME_EMAIL");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getIsActive()).isTrue();
    }

    @Test
    @DisplayName("Should not find inactive template by active code search")
    void should_NotFindInactiveTemplate_When_SearchingActiveByCode() {
        // Act
        Optional<NotificationTemplate> found = templateRepository.findActiveTemplateByCode("OLD_TEMPLATE");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find active templates by channel and language")
    void should_FindActiveTemplates_When_ChannelAndLanguageProvided() {
        // Act
        List<NotificationTemplate> templates = templateRepository
                .findActiveTemplatesByChannelAndLanguage(NotificationChannel.EMAIL, "en");

        // Assert
        assertThat(templates).hasSize(1);
        assertThat(templates.get(0).getTemplateCode()).isEqualTo("WELCOME_EMAIL");
    }

    @Test
    @DisplayName("Should check if template exists by code")
    void should_ReturnTrue_When_TemplateCodeExists() {
        // Act
        boolean exists = templateRepository.existsByTemplateCode("WELCOME_EMAIL");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when template code does not exist")
    void should_ReturnFalse_When_TemplateCodeNotExists() {
        // Act
        boolean exists = templateRepository.existsByTemplateCode("INVALID");

        // Assert
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should update template successfully")
    void should_UpdateTemplate_When_Modified() {
        // Arrange
        NotificationTemplate template = templateRepository.findByTemplateCode("WELCOME_EMAIL").orElseThrow();
        template.setIsActive(false);
        template.setBodyTemplate("Updated body content");

        // Act
        templateRepository.save(template);
        NotificationTemplate updated = templateRepository.findByTemplateCode("WELCOME_EMAIL").orElseThrow();

        // Assert
        assertThat(updated.getIsActive()).isFalse();
        assertThat(updated.getBodyTemplate()).isEqualTo("Updated body content");
    }

    @Test
    @DisplayName("Should delete template successfully")
    void should_DeleteTemplate_When_Requested() {
        // Arrange
        NotificationTemplate template = templateRepository.findByTemplateCode("OLD_TEMPLATE").orElseThrow();

        // Act
        templateRepository.delete(template);
        Optional<NotificationTemplate> found = templateRepository.findByTemplateCode("OLD_TEMPLATE");

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should count all templates")
    void should_CountTemplates_When_Called() {
        // Act
        long count = templateRepository.count();

        // Assert
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should find all templates")
    void should_FindAllTemplates_When_Called() {
        // Act
        List<NotificationTemplate> all = templateRepository.findAll();

        // Assert
        assertThat(all).hasSize(3);
    }

    @Test
    @DisplayName("Should handle templates with multiple variables")
    void should_HandleMultipleVariables_When_Saved() {
        // Arrange
        NotificationTemplate multiVarTemplate = NotificationTemplate.builder()
                .templateCode("MULTI_VAR")
                .templateName("Multi Variable Template")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Transfer from {{fromAccount}} to {{toAccount}}")
                .bodyTemplate("Transfer of {{amount}} {{currency}} completed on {{date}}")
                .variables(new ArrayList<>(Arrays.asList("fromAccount", "toAccount", "amount", "currency", "date")))
                .isActive(true)
                .language("en")
                .build();

        // Act
        NotificationTemplate saved = templateRepository.save(multiVarTemplate);
        NotificationTemplate found = templateRepository.findByTemplateCode("MULTI_VAR").orElseThrow();

        // Assert
        assertThat(found.getVariables()).hasSize(5);
        assertThat(found.getVariables()).contains("fromAccount", "toAccount", "amount", "currency", "date");
    }

    @Test
    @DisplayName("Should handle templates with different languages")
    void should_HandleDifferentLanguages_When_Saved() {
        // Arrange
        NotificationTemplate turkishTemplate = NotificationTemplate.builder()
                .templateCode("WELCOME_TR")
                .templateName("Turkish Welcome")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Hoşgeldiniz {{userName}}")
                .bodyTemplate("Sayın {{userName}}, platformumuza hoşgeldiniz.")
                .isActive(true)
                .language("tr")
                .build();

        // Act
        templateRepository.save(turkishTemplate);
        List<NotificationTemplate> turkishTemplates = templateRepository
                .findActiveTemplatesByChannelAndLanguage(NotificationChannel.EMAIL, "tr");

        // Assert
        assertThat(turkishTemplates).hasSize(1);
        assertThat(turkishTemplates.get(0).getLanguage()).isEqualTo("tr");
    }

    @Test
    @DisplayName("Should handle null variables list")
    void should_HandleNullVariables_When_Saved() {
        // Arrange
        NotificationTemplate noVars = NotificationTemplate.builder()
                .templateCode("NO_VARS")
                .templateName("No Variables Template")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Static subject")
                .bodyTemplate("Static body content")
                .variables(null)
                .isActive(true)
                .build();

        // Act
        NotificationTemplate saved = templateRepository.save(noVars);
        NotificationTemplate found = templateRepository.findByTemplateCode("NO_VARS").orElseThrow();

        // Assert
        assertThat(found.getVariables()).isNull();
    }
}
