package com.banking.swift.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GPI Tracker Entry - Represents a single hop in the payment journey
 *
 * Each entry represents the payment passing through an intermediary bank
 * in the correspondent banking chain from sender to beneficiary.
 */
@Entity
@Table(name = "gpi_tracker_entries", indexes = {
        @Index(name = "idx_gpi_uetr", columnList = "uetr"),
        @Index(name = "idx_gpi_sequence", columnList = "uetr, sequence_number"),
        @Index(name = "idx_gpi_timestamp", columnList = "timestamp")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GpiTrackerEntry implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * UETR (Unique End-to-End Transaction Reference) - ISO 20022 format
     * 36-character UUID format: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
     */
    @Column(name = "uetr", nullable = false, length = 36)
    private String uetr;

    /**
     * Sequence number in the payment chain
     * 0 = Originating bank
     * 1 = First intermediary
     * 2 = Second intermediary
     * etc.
     * Last = Beneficiary bank
     */
    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    /**
     * BIC of the bank processing this hop
     */
    @Column(name = "bank_bic", nullable = false, length = 11)
    private String bankBic;

    /**
     * Name of the bank
     */
    @Column(name = "bank_name", nullable = false, length = 140)
    private String bankName;

    /**
     * Country of the bank (ISO 3166-1 alpha-2)
     */
    @Column(name = "bank_country", nullable = false, length = 2)
    private String bankCountry;

    /**
     * GPI status at this hop
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 4)
    private GpiStatus status;

    /**
     * Timestamp when the payment reached this bank
     */
    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    /**
     * Amount at this stage (may differ due to deductions)
     */
    @Column(name = "amount", precision = 19, scale = 2)
    private BigDecimal amount;

    /**
     * Currency code (ISO 4217)
     */
    @Column(name = "currency", length = 3)
    private String currency;

    /**
     * Charges deducted at this bank (if any)
     */
    @Column(name = "charges_deducted", precision = 19, scale = 2)
    private BigDecimal chargesDeducted;

    /**
     * Expected completion time at this bank (SLA)
     */
    @Column(name = "expected_completion")
    private LocalDateTime expectedCompletion;

    /**
     * Actual completion time
     */
    @Column(name = "actual_completion")
    private LocalDateTime actualCompletion;

    /**
     * Reason code (if rejected or delayed)
     */
    @Column(name = "reason_code", length = 4)
    private String reasonCode;

    /**
     * Additional narrative information
     */
    @Column(name = "narrative", length = 500)
    private String narrative;

    /**
     * Is this the final destination?
     */
    @Column(name = "is_final_destination")
    private Boolean isFinalDestination = false;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Calculate processing time in seconds
     */
    public Long getProcessingTimeSeconds() {
        if (actualCompletion != null && timestamp != null) {
            return java.time.Duration.between(timestamp, actualCompletion).getSeconds();
        }
        return null;
    }

    /**
     * Check if processing exceeded SLA
     */
    public Boolean isOverdue() {
        if (expectedCompletion != null && actualCompletion != null) {
            return actualCompletion.isAfter(expectedCompletion);
        }
        if (expectedCompletion != null && actualCompletion == null) {
            return LocalDateTime.now().isAfter(expectedCompletion);
        }
        return false;
    }
}
