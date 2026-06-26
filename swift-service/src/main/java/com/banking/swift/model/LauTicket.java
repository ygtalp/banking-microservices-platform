package com.banking.swift.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * LAU (Login Authentication & Utilization) Ticket
 *
 * LAU is a SWIFT security standard for authenticating users and tracking their actions.
 * Each ticket represents a user session and all SWIFT operations must be linked to a valid LAU ticket.
 */
@Entity
@Table(name = "lau_tickets", indexes = {
        @Index(name = "idx_lau_ticket_id", columnList = "ticket_id", unique = true),
        @Index(name = "idx_lau_user_id", columnList = "user_id"),
        @Index(name = "idx_lau_status", columnList = "status"),
        @Index(name = "idx_lau_created_at", columnList = "created_at")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LauTicket implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique ticket identifier
     * Format: LAU-{timestamp}-{random}
     */
    @Column(name = "ticket_id", nullable = false, unique = true, length = 64)
    private String ticketId;

    /**
     * User ID who owns this ticket
     */
    @Column(name = "user_id", nullable = false, length = 50)
    private String userId;

    /**
     * Username
     */
    @Column(name = "username", nullable = false, length = 100)
    private String username;

    /**
     * User roles (comma-separated)
     */
    @Column(name = "user_roles", length = 500)
    private String userRoles;

    /**
     * Encrypted ticket data
     * Contains: user_id, timestamp, random_salt, signature
     */
    @Column(name = "encrypted_ticket", columnDefinition = "TEXT")
    private String encryptedTicket;

    /**
     * Session ID from authentication service
     */
    @Column(name = "session_id", length = 100)
    private String sessionId;

    /**
     * IP address of the client
     */
    @Column(name = "client_ip", length = 45)
    private String clientIp;

    /**
     * User agent string
     */
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    /**
     * Ticket status
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LauTicketStatus status;

    /**
     * When the ticket was created
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * When the ticket expires
     * Default: 8 hours from creation
     */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    /**
     * When the ticket was last used
     */
    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    /**
     * When the ticket was invalidated (logged out)
     */
    @Column(name = "invalidated_at")
    private LocalDateTime invalidatedAt;

    /**
     * Number of operations performed with this ticket
     */
    @Column(name = "operation_count")
    private Integer operationCount = 0;

    /**
     * Last operation type
     */
    @Column(name = "last_operation", length = 100)
    private String lastOperation;

    /**
     * Invalidation reason (if status = INVALIDATED)
     */
    @Column(name = "invalidation_reason", length = 500)
    private String invalidationReason;

    /**
     * Check if ticket is valid
     */
    public boolean isValid() {
        if (status != LauTicketStatus.ACTIVE) {
            return false;
        }
        return expiresAt.isAfter(LocalDateTime.now());
    }

    /**
     * Check if ticket is expired
     */
    public boolean isExpired() {
        return expiresAt.isBefore(LocalDateTime.now());
    }

    /**
     * Record operation usage
     */
    public void recordOperation(String operationType) {
        this.lastUsedAt = LocalDateTime.now();
        this.lastOperation = operationType;
        this.operationCount++;
    }

    /**
     * Invalidate ticket
     */
    public void invalidate(String reason) {
        this.status = LauTicketStatus.INVALIDATED;
        this.invalidatedAt = LocalDateTime.now();
        this.invalidationReason = reason;
    }

    /**
     * Ticket status enum
     */
    public enum LauTicketStatus {
        ACTIVE,      // Ticket is valid and can be used
        EXPIRED,     // Ticket has expired (natural expiration)
        INVALIDATED, // Ticket was manually invalidated (logout, security)
        REVOKED      // Ticket was revoked (admin action, security incident)
    }
}
