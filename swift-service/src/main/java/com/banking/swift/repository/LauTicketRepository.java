package com.banking.swift.repository;

import com.banking.swift.model.LauTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LauTicketRepository extends JpaRepository<LauTicket, Long> {

    /**
     * Find ticket by ticket ID
     */
    Optional<LauTicket> findByTicketId(String ticketId);

    /**
     * Find active tickets for a user
     */
    List<LauTicket> findByUserIdAndStatus(String userId, LauTicket.LauTicketStatus status);

    /**
     * Find all active tickets
     */
    List<LauTicket> findByStatus(LauTicket.LauTicketStatus status);

    /**
     * Find expired tickets (not yet marked as expired)
     */
    @Query("SELECT t FROM LauTicket t WHERE t.status = 'ACTIVE' AND t.expiresAt < :now")
    List<LauTicket> findExpiredTickets(@Param("now") LocalDateTime now);

    /**
     * Find tickets by session ID
     */
    Optional<LauTicket> findBySessionId(String sessionId);

    /**
     * Count active tickets for a user
     */
    long countByUserIdAndStatus(String userId, LauTicket.LauTicketStatus status);

    /**
     * Find tickets created within a time range
     */
    List<LauTicket> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Find tickets by user and IP address
     */
    List<LauTicket> findByUserIdAndClientIp(String userId, String clientIp);

    /**
     * Find most recently used ticket for a user
     */
    @Query("SELECT t FROM LauTicket t WHERE t.userId = :userId AND t.status = 'ACTIVE' " +
           "ORDER BY t.lastUsedAt DESC")
    Optional<LauTicket> findMostRecentActiveTicketByUserId(@Param("userId") String userId);

    /**
     * Get total operation count for a user
     */
    @Query("SELECT SUM(t.operationCount) FROM LauTicket t WHERE t.userId = :userId")
    Long getTotalOperationCountByUserId(@Param("userId") String userId);
}
