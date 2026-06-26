package com.banking.sepa.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SepaTransfer Entity Tests")
class SepaTransferTest {

    @Test
    @DisplayName("Should build SEPA transfer with all fields")
    void should_BuildSepaTransfer_When_AllFieldsProvided() {
        // Arrange & Act
        LocalDate requestedDate = LocalDate.now();
        LocalDate valueDate = LocalDate.now().plusDays(1);

        SepaTransfer transfer = SepaTransfer.builder()
                .sepaReference("SEPA-123456789")
                .transferType(SepaTransfer.SepaTransferType.SCT)
                .status(SepaTransfer.SepaTransferStatus.PENDING)
                .debtorIban("DE89370400440532013000")
                .debtorName("John Doe")
                .debtorAccountNumber("ACC-123")
                .debtorBic("DEUTDEFF")
                .creditorIban("FR1420041010050500013M02606")
                .creditorName("Jane Smith")
                .creditorBic("BNPAFRPP")
                .amount(new BigDecimal("1000.00"))
                .currency("EUR")
                .remittanceInformation("Invoice 12345")
                .endToEndId("E2E-123456")
                .messageId("MSG-123456")
                .requestedExecutionDate(requestedDate)
                .valueDate(valueDate)
                .chargeBearer("SLEV")
                .isoXml("<Document></Document>")
                .build();

        // Assert
        assertThat(transfer.getSepaReference()).isEqualTo("SEPA-123456789");
        assertThat(transfer.getTransferType()).isEqualTo(SepaTransfer.SepaTransferType.SCT);
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.PENDING);
        assertThat(transfer.getDebtorIban()).isEqualTo("DE89370400440532013000");
        assertThat(transfer.getDebtorName()).isEqualTo("John Doe");
        assertThat(transfer.getCreditorIban()).isEqualTo("FR1420041010050500013M02606");
        assertThat(transfer.getCreditorName()).isEqualTo("Jane Smith");
        assertThat(transfer.getAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(transfer.getCurrency()).isEqualTo("EUR");
        assertThat(transfer.getRemittanceInformation()).isEqualTo("Invoice 12345");
    }

    @Test
    @DisplayName("Should generate SEPA reference on pre-persist")
    void should_GenerateSepaReference_When_PrePersistCalled() {
        // Arrange
        SepaTransfer transfer = new SepaTransfer();

        // Act
        transfer.prePersist();

        // Assert
        assertThat(transfer.getSepaReference()).isNotNull();
        assertThat(transfer.getSepaReference()).startsWith("SEPA-");
    }

    @Test
    @DisplayName("Should set default status to PENDING on pre-persist")
    void should_SetDefaultStatus_When_PrePersistCalled() {
        // Arrange
        SepaTransfer transfer = new SepaTransfer();

        // Act
        transfer.prePersist();

        // Assert
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.PENDING);
    }

    @Test
    @DisplayName("Should set default currency to EUR on pre-persist")
    void should_SetDefaultCurrency_When_PrePersistCalled() {
        // Arrange
        SepaTransfer transfer = new SepaTransfer();

        // Act
        transfer.prePersist();

        // Assert
        assertThat(transfer.getCurrency()).isEqualTo("EUR");
    }

    @Test
    @DisplayName("Should set default charge bearer to SLEV on pre-persist")
    void should_SetDefaultChargeBearer_When_PrePersistCalled() {
        // Arrange
        SepaTransfer transfer = new SepaTransfer();

        // Act
        transfer.prePersist();

        // Assert
        assertThat(transfer.getChargeBearer()).isEqualTo("SLEV");
    }

    @Test
    @DisplayName("Should not override existing SEPA reference on pre-persist")
    void should_KeepExistingSepaReference_When_PrePersistCalled() {
        // Arrange
        SepaTransfer transfer = SepaTransfer.builder()
                .sepaReference("SEPA-CUSTOM-123")
                .build();

        // Act
        transfer.prePersist();

        // Assert
        assertThat(transfer.getSepaReference()).isEqualTo("SEPA-CUSTOM-123");
    }

    @Test
    @DisplayName("Should handle SCT transfer type")
    void should_HandleSCT_When_TransferTypeSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .transferType(SepaTransfer.SepaTransferType.SCT)
                .build();

        // Assert
        assertThat(transfer.getTransferType()).isEqualTo(SepaTransfer.SepaTransferType.SCT);
    }

    @Test
    @DisplayName("Should handle SCT_INST transfer type")
    void should_HandleSCTInst_When_TransferTypeSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .transferType(SepaTransfer.SepaTransferType.SCT_INST)
                .build();

        // Assert
        assertThat(transfer.getTransferType()).isEqualTo(SepaTransfer.SepaTransferType.SCT_INST);
    }

    @Test
    @DisplayName("Should handle SDD_CORE transfer type")
    void should_HandleSDDCore_When_TransferTypeSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .transferType(SepaTransfer.SepaTransferType.SDD_CORE)
                .build();

        // Assert
        assertThat(transfer.getTransferType()).isEqualTo(SepaTransfer.SepaTransferType.SDD_CORE);
    }

    @Test
    @DisplayName("Should handle SDD_B2B transfer type")
    void should_HandleSDDB2B_When_TransferTypeSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .transferType(SepaTransfer.SepaTransferType.SDD_B2B)
                .build();

        // Assert
        assertThat(transfer.getTransferType()).isEqualTo(SepaTransfer.SepaTransferType.SDD_B2B);
    }

    @Test
    @DisplayName("Should handle all SEPA transfer statuses")
    void should_HandleAllStatuses_When_Set() {
        assertThat(SepaTransfer.SepaTransferStatus.PENDING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.VALIDATING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.VALIDATED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.DEBITING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.DEBITED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.SUBMITTING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.SUBMITTED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.PROCESSING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.COMPLETED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.COMPENSATING).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.COMPENSATED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.FAILED).isNotNull();
        assertThat(SepaTransfer.SepaTransferStatus.REJECTED).isNotNull();
    }

    @Test
    @DisplayName("Should handle BigDecimal amount precision")
    void should_HandleBigDecimalPrecision_When_AmountSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .amount(new BigDecimal("12345.67"))
                .build();

        // Assert
        assertThat(transfer.getAmount()).isEqualByComparingTo(new BigDecimal("12345.67"));
    }

    @Test
    @DisplayName("Should handle German IBAN")
    void should_HandleGermanIBAN_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debtorIban("DE89370400440532013000")
                .build();

        // Assert
        assertThat(transfer.getDebtorIban()).isEqualTo("DE89370400440532013000");
        assertThat(transfer.getDebtorIban()).hasSize(22);
    }

    @Test
    @DisplayName("Should handle French IBAN")
    void should_HandleFrenchIBAN_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .creditorIban("FR1420041010050500013M02606")
                .build();

        // Assert
        assertThat(transfer.getCreditorIban()).isEqualTo("FR1420041010050500013M02606");
        assertThat(transfer.getCreditorIban()).hasSize(27);
    }

    @Test
    @DisplayName("Should handle Dutch IBAN")
    void should_HandleDutchIBAN_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debtorIban("NL91ABNA0417164300")
                .build();

        // Assert
        assertThat(transfer.getDebtorIban()).isEqualTo("NL91ABNA0417164300");
        assertThat(transfer.getDebtorIban()).hasSize(18);
    }

    @Test
    @DisplayName("Should handle BIC codes")
    void should_HandleBICCodes_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debtorBic("DEUTDEFF")
                .creditorBic("BNPAFRPP")
                .build();

        // Assert
        assertThat(transfer.getDebtorBic()).isEqualTo("DEUTDEFF");
        assertThat(transfer.getCreditorBic()).isEqualTo("BNPAFRPP");
    }

    @Test
    @DisplayName("Should handle debtor information")
    void should_HandleDebtorInfo_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debtorIban("DE89370400440532013000")
                .debtorName("John Doe")
                .debtorAccountNumber("ACC-123")
                .debtorBic("DEUTDEFF")
                .build();

        // Assert
        assertThat(transfer.getDebtorIban()).isEqualTo("DE89370400440532013000");
        assertThat(transfer.getDebtorName()).isEqualTo("John Doe");
        assertThat(transfer.getDebtorAccountNumber()).isEqualTo("ACC-123");
        assertThat(transfer.getDebtorBic()).isEqualTo("DEUTDEFF");
    }

    @Test
    @DisplayName("Should handle creditor information")
    void should_HandleCreditorInfo_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .creditorIban("FR1420041010050500013M02606")
                .creditorName("Jane Smith")
                .creditorBic("BNPAFRPP")
                .build();

        // Assert
        assertThat(transfer.getCreditorIban()).isEqualTo("FR1420041010050500013M02606");
        assertThat(transfer.getCreditorName()).isEqualTo("Jane Smith");
        assertThat(transfer.getCreditorBic()).isEqualTo("BNPAFRPP");
    }

    @Test
    @DisplayName("Should handle remittance information")
    void should_HandleRemittanceInfo_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .remittanceInformation("Invoice 12345 - Payment for services")
                .build();

        // Assert
        assertThat(transfer.getRemittanceInformation())
                .isEqualTo("Invoice 12345 - Payment for services");
    }

    @Test
    @DisplayName("Should handle end-to-end ID")
    void should_HandleEndToEndId_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .endToEndId("E2E-123456789")
                .build();

        // Assert
        assertThat(transfer.getEndToEndId()).isEqualTo("E2E-123456789");
    }

    @Test
    @DisplayName("Should handle message ID")
    void should_HandleMessageId_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .messageId("MSG-987654321")
                .build();

        // Assert
        assertThat(transfer.getMessageId()).isEqualTo("MSG-987654321");
    }

    @Test
    @DisplayName("Should handle requested execution date")
    void should_HandleRequestedExecutionDate_When_Set() {
        // Arrange
        LocalDate requestedDate = LocalDate.now().plusDays(2);

        // Act
        SepaTransfer transfer = SepaTransfer.builder()
                .requestedExecutionDate(requestedDate)
                .build();

        // Assert
        assertThat(transfer.getRequestedExecutionDate()).isEqualTo(requestedDate);
    }

    @Test
    @DisplayName("Should handle value date")
    void should_HandleValueDate_When_Set() {
        // Arrange
        LocalDate valueDate = LocalDate.now().plusDays(3);

        // Act
        SepaTransfer transfer = SepaTransfer.builder()
                .valueDate(valueDate)
                .build();

        // Assert
        assertThat(transfer.getValueDate()).isEqualTo(valueDate);
    }

    @Test
    @DisplayName("Should handle ISO 20022 XML")
    void should_HandleIsoXml_When_Set() {
        // Arrange
        String isoXml = "<Document><CstmrCdtTrfInitn></CstmrCdtTrfInitn></Document>";

        // Act
        SepaTransfer transfer = SepaTransfer.builder()
                .isoXml(isoXml)
                .build();

        // Assert
        assertThat(transfer.getIsoXml()).isEqualTo(isoXml);
        assertThat(transfer.getIsoXml()).contains("Document");
    }

    @Test
    @DisplayName("Should handle SAGA tracking fields")
    void should_HandleSagaTracking_When_Set() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debitTransactionId("TXN-123")
                .submissionId("SUB-456")
                .externalReference("EXT-789")
                .build();

        // Assert
        assertThat(transfer.getDebitTransactionId()).isEqualTo("TXN-123");
        assertThat(transfer.getSubmissionId()).isEqualTo("SUB-456");
        assertThat(transfer.getExternalReference()).isEqualTo("EXT-789");
    }

    @Test
    @DisplayName("Should handle processed timestamp")
    void should_HandleProcessedAt_When_Set() {
        // Arrange
        LocalDateTime processedTime = LocalDateTime.now();

        // Act
        SepaTransfer transfer = SepaTransfer.builder()
                .processedAt(processedTime)
                .build();

        // Assert
        assertThat(transfer.getProcessedAt()).isEqualToIgnoringSeconds(processedTime);
    }

    @Test
    @DisplayName("Should handle error message")
    void should_HandleErrorMessage_When_TransferFails() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .status(SepaTransfer.SepaTransferStatus.FAILED)
                .errorMessage("Insufficient funds in debtor account")
                .build();

        // Assert
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.FAILED);
        assertThat(transfer.getErrorMessage()).isEqualTo("Insufficient funds in debtor account");
    }

    @Test
    @DisplayName("Should handle null values for optional fields")
    void should_HandleNullValues_When_OptionalFieldsNotSet() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .debtorIban("DE89370400440532013000")
                .debtorName("John Doe")
                .creditorIban("FR1420041010050500013M02606")
                .creditorName("Jane Smith")
                .amount(new BigDecimal("1000.00"))
                .endToEndId("E2E-123")
                .build();

        // Assert
        assertThat(transfer.getDebtorAccountNumber()).isNull();
        assertThat(transfer.getDebtorBic()).isNull();
        assertThat(transfer.getCreditorBic()).isNull();
        assertThat(transfer.getRemittanceInformation()).isNull();
        assertThat(transfer.getMessageId()).isNull();
        assertThat(transfer.getRequestedExecutionDate()).isNull();
        assertThat(transfer.getValueDate()).isNull();
        assertThat(transfer.getIsoXml()).isNull();
        assertThat(transfer.getErrorMessage()).isNull();
    }

    @Test
    @DisplayName("Should handle SEPA transfer lifecycle")
    void should_HandleLifecycle_When_TransferProcessed() {
        // Arrange & Act
        SepaTransfer transfer = SepaTransfer.builder()
                .sepaReference("SEPA-LIFECYCLE")
                .transferType(SepaTransfer.SepaTransferType.SCT)
                .status(SepaTransfer.SepaTransferStatus.PENDING)
                .debtorIban("DE89370400440532013000")
                .debtorName("Sender")
                .creditorIban("FR1420041010050500013M02606")
                .creditorName("Receiver")
                .amount(new BigDecimal("500.00"))
                .currency("EUR")
                .endToEndId("E2E-LIFECYCLE")
                .build();

        // Assert - Initial state
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.PENDING);

        // Simulate status progression
        transfer.setStatus(SepaTransfer.SepaTransferStatus.VALIDATING);
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.VALIDATING);

        transfer.setStatus(SepaTransfer.SepaTransferStatus.VALIDATED);
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.VALIDATED);

        transfer.setStatus(SepaTransfer.SepaTransferStatus.COMPLETED);
        assertThat(transfer.getStatus()).isEqualTo(SepaTransfer.SepaTransferStatus.COMPLETED);
    }
}
