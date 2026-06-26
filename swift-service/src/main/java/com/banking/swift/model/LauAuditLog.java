package com.banking.swift.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * LAU Audit Log - Records all operations performed with LAU tickets
 *
 * Required by SWIFT compliance for complete audit trail of user actions.
 */
@Entity
@Table(name = "lau_audit_logs", indexes = {
        @Index(name = "idx_lau_audit_ticket_id", columnList = "lau_ticket_id"),
        @Index(name = "idx_lau_audit_user_id", columnList = "user_id"),
        @Index(name = "idx_lau_audit_operation", columnList = "operation_type"),
        @Index(name = "idx_lau_audit_timestamp", columnList = "timestamp")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LauAuditLog implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * LAU ticket ID
     */
    @Column(name = "lau_ticket_id", nullable = false, length = 64)
    private String lauTicketId;

    /**
     * User who performed the operation
     */
    @Column(name = "user_id", nullable = false, length = 50)
    private String userId;

    /**
     * Username
     */
    @Column(name = "username", nullable = false, length = 100)
    private String username;

    /**
     * Operation type
     */
    @Column(name = "operation_type", nullable = false, length = 50)
    private String operationType;

    /**
     * SWIFT transfer reference (if applicable)
     */
    @Column(name = "swift_reference", length = 16)
    private String swiftReference;

    /**
     * Operation details (JSON format)
     */
    @Column(name = "operation_details", columnDefinition = "TEXT")
    private String operationDetails;

    /**
     * Operation result
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 20)
    private LauOperationResult result;

    /**
     * Error message (if result = FAILURE)
     */
    @Column(name = "error_message", length = 500)
    private String errorMessage;

    /**
     * IP address
     */
    @Column(name = "client_ip", length = 45)
    private String clientIp;

    /**
     * When the operation was performed
     */
    @CreatedDate
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime timestamp;

    /**
     * Processing time in milliseconds
     */
    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    /**
     * Additional metadata
     */
    @Column(name = "metadata", length = 1000)
    private String metadata;

    /**
     * Operation result enum
     */
    public enum LauOperationResult {
        SUCCESS,      // Operation completed successfully
        FAILURE,      // Operation failed (business logic error)
        ERROR,        // Technical error occurred
        UNAUTHORIZED, // User not authorized for operation
        DENIED        // Operation explicitly denied (compliance, risk)
    }
}
