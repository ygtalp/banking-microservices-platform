package com.banking.notification.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("NotificationTemplate Entity Tests")
class NotificationTemplateTest {

    @Test
    @DisplayName("Should build notification template with all fields")
    void should_BuildTemplate_When_AllFieldsProvided() {
        // Arrange
        List<String> variables = Arrays.asList("accountNumber", "amount", "date");

        // Act
        NotificationTemplate template = NotificationTemplate.builder()
                .templateCode("WELCOME_EMAIL")
                .templateName("Welcome Email")
                .channel(NotificationChannel.EMAIL)
                .subjectTemplate("Welcome {{userName}}!")
                .bodyTemplate("Dear {{userName}}, your account {{accountNumber}} has been created.")
                .variables(variables)
                .isActive(true)
                .language("en")
                .build();

        // Assert
        assertThat(template.getTemplateCode()).isEqualTo("WELCOME_EMAIL");
        assertThat(template.getTemplateName()).isEqualTo("Welcome Email");
        assertThat(template.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(template.getSubjectTemplate()).isEqualTo("Welcome {{userName}}!");
        assertThat(template.getBodyTemplate()).contains("{{userName}}");
        assertThat(template.getBodyTemplate()).contains("{{accountNumber}}");
        assertThat(template.getVariables()).hasSize(3);
        assertThat(template.getIsActive()).isTrue();
        assertThat(template.getLanguage()).isEqualTo("en");
    }

    @Test
    @DisplayName("Should handle all notification channels")
    void should_HandleAllChannels_When_TemplateCreated() {
        // Test EMAIL
        NotificationTemplate email = NotificationTemplate.builder()
                .channel(NotificationChannel.EMAIL)
                .build();
        assertThat(email.getChannel()).isEqualTo(NotificationChannel.EMAIL);

        // Test SMS
        NotificationTemplate sms = NotificationTemplate.builder()
                .channel(NotificationChannel.SMS)
                .build();
        assertThat(sms.getChannel()).isEqualTo(NotificationChannel.SMS);

        // Test PUSH
        NotificationTemplate push = NotificationTemplate.builder()
                .channel(NotificationChannel.PUSH)
                .build();
        assertThat(push.getChannel()).isEqualTo(NotificationChannel.PUSH);

        // Test IN_APP
        NotificationTemplate inApp = NotificationTemplate.builder()
                .channel(NotificationChannel.IN_APP)
                .build();
        assertThat(inApp.getChannel()).isEqualTo(NotificationChannel.IN_APP);
    }

    @Test
    @DisplayName("Should return true when template is applicable for channel")
    void should_ReturnTrue_When_TemplateIsApplicableForChannel() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .channel(NotificationChannel.EMAIL)
                .isActive(true)
                .build();

        // Act & Assert
        assertThat(template.isApplicableFor(NotificationChannel.EMAIL)).isTrue();
    }

    @Test
    @DisplayName("Should return false when template is not applicable for channel")
    void should_ReturnFalse_When_TemplateNotApplicableForChannel() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .channel(NotificationChannel.EMAIL)
                .isActive(true)
                .build();

        // Act & Assert
        assertThat(template.isApplicableFor(NotificationChannel.SMS)).isFalse();
    }

    @Test
    @DisplayName("Should return false when template is inactive")
    void should_ReturnFalse_When_TemplateIsInactive() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .channel(NotificationChannel.EMAIL)
                .isActive(false)
                .build();

        // Act & Assert
        assertThat(template.isApplicableFor(NotificationChannel.EMAIL)).isFalse();
    }

    @Test
    @DisplayName("Should render subject with parameters")
    void should_RenderSubject_When_ParametersProvided() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .subjectTemplate("Welcome {{userName}}!")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("userName", "John Doe");

        // Act
        String rendered = template.renderSubject(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Welcome John Doe!");
    }

    @Test
    @DisplayName("Should render subject with multiple parameters")
    void should_RenderSubjectWithMultipleParams_When_Provided() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .subjectTemplate("Transfer from {{fromAccount}} to {{toAccount}}")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("fromAccount", "ACC-123");
        parameters.put("toAccount", "ACC-456");

        // Act
        String rendered = template.renderSubject(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Transfer from ACC-123 to ACC-456");
    }

    @Test
    @DisplayName("Should render body with parameters")
    void should_RenderBody_When_ParametersProvided() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("Dear {{userName}}, your account {{accountNumber}} has been created.")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("userName", "John Doe");
        parameters.put("accountNumber", "ACC-123456");

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Dear John Doe, your account ACC-123456 has been created.");
    }

    @Test
    @DisplayName("Should render body with complex template")
    void should_RenderComplexBody_When_MultipleParametersProvided() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("Transfer of {{amount}} {{currency}} from {{fromAccount}} to {{toAccount}} completed on {{date}}.")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("amount", "1000.00");
        parameters.put("currency", "TRY");
        parameters.put("fromAccount", "ACC-123");
        parameters.put("toAccount", "ACC-456");
        parameters.put("date", "2026-01-15");

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Transfer of 1000.00 TRY from ACC-123 to ACC-456 completed on 2026-01-15.");
    }

    @Test
    @DisplayName("Should handle missing parameters in subject")
    void should_HandleMissingParameters_When_RenderingSubject() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .subjectTemplate("Welcome {{userName}}!")
                .build();

        Map<String, String> parameters = new HashMap<>();
        // userName not provided

        // Act
        String rendered = template.renderSubject(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Welcome {{userName}}!"); // Placeholder remains
    }

    @Test
    @DisplayName("Should handle missing parameters in body")
    void should_HandleMissingParameters_When_RenderingBody() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("Dear {{userName}}, your balance is {{balance}}.")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("userName", "John");
        // balance not provided

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Dear John, your balance is {{balance}}.");
    }

    @Test
    @DisplayName("Should handle empty parameters map")
    void should_HandleEmptyParameters_When_Rendering() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("Dear {{userName}}, welcome!")
                .build();

        // Act
        String rendered = template.renderBody(new HashMap<>());

        // Assert
        assertThat(rendered).isEqualTo("Dear {{userName}}, welcome!");
    }

    @Test
    @DisplayName("Should handle template without placeholders")
    void should_HandleTemplateWithoutPlaceholders_When_Rendering() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("This is a static message without placeholders.")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("unused", "value");

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isEqualTo("This is a static message without placeholders.");
    }

    @Test
    @DisplayName("Should handle null subject template")
    void should_HandleNullSubjectTemplate_When_Rendering() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .subjectTemplate(null)
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("userName", "John");

        // Act
        String rendered = template.renderSubject(parameters);

        // Assert
        assertThat(rendered).isNull();
    }

    @Test
    @DisplayName("Should handle null body template")
    void should_HandleNullBodyTemplate_When_Rendering() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate(null)
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("userName", "John");

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isNull();
    }

    @Test
    @DisplayName("Should handle active template")
    void should_HandleActiveTemplate_When_IsActiveTrue() {
        // Arrange & Act
        NotificationTemplate template = NotificationTemplate.builder()
                .isActive(true)
                .build();

        // Assert
        assertThat(template.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("Should handle inactive template")
    void should_HandleInactiveTemplate_When_IsActiveFalse() {
        // Arrange & Act
        NotificationTemplate template = NotificationTemplate.builder()
                .isActive(false)
                .build();

        // Assert
        assertThat(template.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("Should handle null variables list")
    void should_HandleNullVariables_When_NotProvided() {
        // Arrange & Act
        NotificationTemplate template = NotificationTemplate.builder()
                .variables(null)
                .build();

        // Assert
        assertThat(template.getVariables()).isNull();
    }

    @Test
    @DisplayName("Should handle empty variables list")
    void should_HandleEmptyVariables_When_EmptyListProvided() {
        // Arrange & Act
        NotificationTemplate template = NotificationTemplate.builder()
                .variables(Arrays.asList())
                .build();

        // Assert
        assertThat(template.getVariables()).isEmpty();
    }

    @Test
    @DisplayName("Should handle multiple languages")
    void should_HandleMultipleLanguages_When_TemplateCreated() {
        // Test English
        NotificationTemplate en = NotificationTemplate.builder()
                .language("en")
                .build();
        assertThat(en.getLanguage()).isEqualTo("en");

        // Test Turkish
        NotificationTemplate tr = NotificationTemplate.builder()
                .language("tr")
                .build();
        assertThat(tr.getLanguage()).isEqualTo("tr");

        // Test Dutch
        NotificationTemplate nl = NotificationTemplate.builder()
                .language("nl")
                .build();
        assertThat(nl.getLanguage()).isEqualTo("nl");
    }

    @Test
    @DisplayName("Should handle case-sensitive placeholders")
    void should_HandleCaseSensitivePlaceholders_When_Rendering() {
        // Arrange
        NotificationTemplate template = NotificationTemplate.builder()
                .bodyTemplate("Hello {{UserName}} and {{username}}")
                .build();

        Map<String, String> parameters = new HashMap<>();
        parameters.put("UserName", "JOHN");
        parameters.put("username", "john");

        // Act
        String rendered = template.renderBody(parameters);

        // Assert
        assertThat(rendered).isEqualTo("Hello JOHN and john");
    }
}
