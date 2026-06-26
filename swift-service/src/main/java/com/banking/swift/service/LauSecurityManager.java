package com.banking.swift.service;

import com.banking.swift.model.LauAuditLog;
import com.banking.swift.model.LauTicket;
import com.banking.swift.repository.LauAuditLogRepository;
import com.banking.swift.repository.LauTicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * LAU (Login Authentication & Utilization) Security Manager
 *
 * Manages LAU tickets for SWIFT operations compliance.
 * LAU is a SWIFT standard for authenticating users and tracking their actions.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class LauSecurityManager {

    private final LauTicketRepository lauTicketRepository;
    private final LauAuditLogRepository lauAuditLogRepository;

    // Encryption key (in production, load from secure vault)
    private static final String ENCRYPTION_KEY = "BankingSWIFTLAU2026SecureKey32!"; // 32 bytes for AES-256

    /**
     * Generate LAU ticket for a user
     */
    public LauTicket generateTicket(String userId, String username, String userRoles,
                                     String sessionId, String clientIp, String userAgent) {
        log.info("Generating LAU ticket for user: {}", userId);

        // Generate unique ticket ID
        String ticketId = generateTicketId();

        // Create ticket data
        String ticketData = String.format("%s|%s|%s|%s",
                userId,
                LocalDateTime.now().toString(),
                UUID.randomUUID().toString(), // Random salt
                sessionId
        );

        // Encrypt ticket data
        String encryptedTicket = encrypt(ticketData);

        // Create ticket
        LauTicket ticket = LauTicket.builder()
                .ticketId(ticketId)
                .userId(userId)
                .username(username)
                .userRoles(userRoles)
                .encryptedTicket(encryptedTicket)
                .sessionId(sessionId)
                .clientIp(clientIp)
                .userAgent(userAgent)
                .status(LauTicket.LauTicketStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusHours(8)) // 8-hour session
                .operationCount(0)
                .build();

        LauTicket savedTicket = lauTicketRepository.save(ticket);

        // Log ticket generation
        logOperation(ticketId, userId, username, "TICKET_GENERATION",
                null, "LAU ticket generated", LauAuditLog.LauOperationResult.SUCCESS,
                null, clientIp, 0L);

        log.info("LAU ticket generated: {}", ticketId);

        return savedTicket;
    }

    /**
     * Validate LAU ticket
     */
    public boolean validateTicket(String ticketId) {
        log.debug("Validating LAU ticket: {}", ticketId);

        LauTicket ticket = lauTicketRepository.findByTicketId(ticketId).orElse(null);

        if (ticket == null) {
            log.warn("LAU ticket not found: {}", ticketId);
            return false;
        }

        // Check if expired
        if (ticket.isExpired() && ticket.getStatus() == LauTicket.LauTicketStatus.ACTIVE) {
            ticket.setStatus(LauTicket.LauTicketStatus.EXPIRED);
            lauTicketRepository.save(ticket);
            log.warn("LAU ticket expired: {}", ticketId);
            return false;
        }

        return ticket.isValid();
    }

    /**
     * Get ticket by ID
     */
    public LauTicket getTicket(String ticketId) {
        return lauTicketRepository.findByTicketId(ticketId)
                .orElseThrow(() -> new RuntimeException("LAU ticket not found: " + ticketId));
    }

    /**
     * Record operation usage
     */
    public void recordOperation(String ticketId, String operationType, String swiftReference,
                                 String operationDetails) {
        log.debug("Recording operation for LAU ticket: {}", ticketId);

        LauTicket ticket = getTicket(ticketId);

        if (!validateTicket(ticketId)) {
            log.error("Cannot record operation - invalid ticket: {}", ticketId);
            logOperation(ticketId, ticket.getUserId(), ticket.getUsername(),
                    operationType, swiftReference, operationDetails,
                    LauAuditLog.LauOperationResult.UNAUTHORIZED,
                    "Invalid or expired LAU ticket", ticket.getClientIp(), 0L);
            throw new RuntimeException("Invalid or expired LAU ticket");
        }

        // Update ticket
        ticket.recordOperation(operationType);
        lauTicketRepository.save(ticket);

        // Log operation
        logOperation(ticketId, ticket.getUserId(), ticket.getUsername(),
                operationType, swiftReference, operationDetails,
                LauAuditLog.LauOperationResult.SUCCESS,
                null, ticket.getClientIp(), 0L);
    }

    /**
     * Invalidate ticket (logout)
     */
    public void invalidateTicket(String ticketId, String reason) {
        log.info("Invalidating LAU ticket: {} - Reason: {}", ticketId, reason);

        LauTicket ticket = getTicket(ticketId);
        ticket.invalidate(reason);
        lauTicketRepository.save(ticket);

        // Log invalidation
        logOperation(ticketId, ticket.getUserId(), ticket.getUsername(),
                "TICKET_INVALIDATION", null,
                "Reason: " + reason,
                LauAuditLog.LauOperationResult.SUCCESS,
                null, ticket.getClientIp(), 0L);
    }

    /**
     * Invalidate all tickets for a user
     */
    public void invalidateUserTickets(String userId, String reason) {
        log.info("Invalidating all LAU tickets for user: {} - Reason: {}", userId, reason);

        List<LauTicket> tickets = lauTicketRepository.findByUserIdAndStatus(
                userId, LauTicket.LauTicketStatus.ACTIVE);

        for (LauTicket ticket : tickets) {
            ticket.invalidate(reason);
        }

        lauTicketRepository.saveAll(tickets);
        log.info("Invalidated {} tickets for user: {}", tickets.size(), userId);
    }

    /**
     * Get audit log for a ticket
     */
    public List<LauAuditLog> getAuditLog(String ticketId) {
        return lauAuditLogRepository.findByLauTicketId(ticketId);
    }

    /**
     * Get user operation history
     */
    public List<LauAuditLog> getUserOperationHistory(String userId, LocalDateTime startDate,
                                                       LocalDateTime endDate) {
        return lauAuditLogRepository.findUserOperationHistory(userId, startDate, endDate);
    }

    /**
     * Get unauthorized access attempts
     */
    public List<LauAuditLog> getUnauthorizedAttempts() {
        return lauAuditLogRepository.findUnauthorizedAttempts();
    }

    /**
     * Clean up expired tickets (scheduled task)
     * Runs every hour
     */
    @Scheduled(cron = "0 0 * * * *")
    public void cleanupExpiredTickets() {
        log.info("Running LAU ticket cleanup...");

        List<LauTicket> expiredTickets = lauTicketRepository.findExpiredTickets(LocalDateTime.now());

        for (LauTicket ticket : expiredTickets) {
            ticket.setStatus(LauTicket.LauTicketStatus.EXPIRED);
        }

        lauTicketRepository.saveAll(expiredTickets);
        log.info("Cleaned up {} expired LAU tickets", expiredTickets.size());
    }

    // Helper methods

    private String generateTicketId() {
        return String.format("LAU-%d-%s",
                System.currentTimeMillis(),
                UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }

    private String encrypt(String data) {
        try {
            SecretKey key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] encryptedBytes = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            log.error("Encryption failed: {}", e.getMessage());
            throw new RuntimeException("Failed to encrypt LAU ticket", e);
        }
    }

    private String decrypt(String encryptedData) {
        try {
            SecretKey key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, key);
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Decryption failed: {}", e.getMessage());
            throw new RuntimeException("Failed to decrypt LAU ticket", e);
        }
    }

    private void logOperation(String ticketId, String userId, String username,
                               String operationType, String swiftReference,
                               String operationDetails, LauAuditLog.LauOperationResult result,
                               String errorMessage, String clientIp, Long processingTimeMs) {
        LauAuditLog auditLog = LauAuditLog.builder()
                .lauTicketId(ticketId)
                .userId(userId)
                .username(username)
                .operationType(operationType)
                .swiftReference(swiftReference)
                .operationDetails(operationDetails)
                .result(result)
                .errorMessage(errorMessage)
                .clientIp(clientIp)
                .processingTimeMs(processingTimeMs)
                .timestamp(LocalDateTime.now())
                .build();

        lauAuditLogRepository.save(auditLog);
    }
}
