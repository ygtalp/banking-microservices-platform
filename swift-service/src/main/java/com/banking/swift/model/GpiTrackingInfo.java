package com.banking.swift.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GPI Tracking Info - Master tracking record for a GPI-enabled payment
 *
 * This entity maintains the overall status and metadata for a payment
 * being tracked through the GPI network.
 */
@Entity
@Table(name = "gpi_tracking_info", indexes = {
        @Index(name = "idx_gpi_tracking_uetr", columnList = "uetr", unique = true),
        @Index(name = "idx_gpi_tracking_transfer_ref", columnList = "swift_transfer_reference"),
        @Index(name = "idx_gpi_tracking_status", columnList = "current_status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GpiTrackingInfo implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * UETR (Unique End-to-End Transaction Reference)
     * Format: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx (36 chars)
     */
    @Column(name = "uetr", nullable = false, unique = true, length = 36)
    private String uetr;

    /**
     * Reference to our SWIFT transfer
     */
    @Column(name = "swift_transfer_reference", nullable = false, length = 16)
    private String swiftTransferReference;

    /**
     * Current GPI status
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false, length = 4)
    private GpiStatus currentStatus;

    /**
     * Original amount sent
     */
    @Column(name = "original_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal originalAmount;

    /**
     * Final amount received by beneficiary
     */
    @Column(name = "final_amount", precision = 19, scale = 2)
    private BigDecimal finalAmount;

    /**
     * Currency code (ISO 4217)
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Total charges deducted across all intermediaries
     */
    @Column(name = "total_charges", precision = 19, scale = 2)
    private BigDecimal totalCharges;

    /**
     * Ordering customer (sender)
     */
    @Column(name = "ordering_customer", nullable = false, length = 140)
    private String orderingCustomer;

    /**
     * Beneficiary customer (receiver)
     */
    @Column(name = "beneficiary_customer", nullable = false, length = 140)
    private String beneficiaryCustomer;

    /**
     * Originating bank BIC
     */
    @Column(name = "originating_bank_bic", nullable = false, length = 11)
    private String originatingBankBic;

    /**
     * Beneficiary bank BIC
     */
    @Column(name = "beneficiary_bank_bic", nullable = false, length = 11)
    private String beneficiaryBankBic;

    /**
     * Number of intermediary banks in the chain
     */
    @Column(name = "intermediary_count")
    private Integer intermediaryCount;

    /**
     * Current bank processing the payment (BIC)
     */
    @Column(name = "current_bank_bic", length = 11)
    private String currentBankBic;

    /**
     * When the payment was initiated
     */
    @Column(name = "initiated_at", nullable = false)
    private LocalDateTime initiatedAt;

    /**
     * Expected completion time (SLA)
     */
    @Column(name = "expected_completion_at")
    private LocalDateTime expectedCompletionAt;

    /**
     * Actual completion time (when status = ACCC)
     */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /**
     * Last status update timestamp
     */
    @Column(name = "last_updated_at")
    private LocalDateTime lastUpdatedAt;

    /**
     * Settlement method (INDA, INGA, COVE)
     */
    @Column(name = "settlement_method", length = 4)
    private String settlementMethod;

    /**
     * Reason for rejection (if status = RJCT)
     */
    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    /**
     * Additional tracking notes
     */
    @Column(name = "tracking_notes", length = 1000)
    private String trackingNotes;

    /**
     * Is tracking active?
     */
    @Column(name = "is_active")
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Update status and timestamp
     */
    public void updateStatus(GpiStatus newStatus) {
        this.currentStatus = newStatus;
        this.lastUpdatedAt = LocalDateTime.now();

        if (newStatus.isFinal()) {
            this.completedAt = LocalDateTime.now();
            this.isActive = false;
        }
    }

    /**
     * Calculate total processing time in seconds
     */
    public Long getTotalProcessingTimeSeconds() {
        if (completedAt != null && initiatedAt != null) {
            return java.time.Duration.between(initiatedAt, completedAt).getSeconds();
        }
        return null;
    }

    /**
     * Calculate charges as percentage of original amount
     */
    public BigDecimal getChargesPercentage() {
        if (totalCharges != null && originalAmount != null && originalAmount.compareTo(BigDecimal.ZERO) > 0) {
            return totalCharges.divide(originalAmount, 4, java.math.RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
        }
        return BigDecimal.ZERO;
    }

    /**
     * Check if payment is overdue
     */
    public Boolean isOverdue() {
        if (expectedCompletionAt != null && !currentStatus.isFinal()) {
            return LocalDateTime.now().isAfter(expectedCompletionAt);
        }
        return false;
    }
}
