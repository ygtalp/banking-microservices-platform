package com.banking.swift.repository;

import com.banking.swift.model.LauAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LauAuditLogRepository extends JpaRepository<LauAuditLog, Long> {

    /**
     * Find audit logs by LAU ticket ID
     */
    List<LauAuditLog> findByLauTicketId(String lauTicketId);

    /**
     * Find audit logs by user ID
     */
    Page<LauAuditLog> findByUserId(String userId, Pageable pageable);

    /**
     * Find audit logs by operation type
     */
    List<LauAuditLog> findByOperationType(String operationType);

    /**
     * Find audit logs by SWIFT reference
     */
    List<LauAuditLog> findBySwiftReference(String swiftReference);

    /**
     * Find audit logs within time range
     */
    List<LauAuditLog> findByTimestampBetween(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Find failed operations
     */
    List<LauAuditLog> findByResult(LauAuditLog.LauOperationResult result);

    /**
     * Find audit logs by user and operation type
     */
    List<LauAuditLog> findByUserIdAndOperationType(String userId, String operationType);

    /**
     * Count operations for a user
     */
    long countByUserId(String userId);

    /**
     * Count operations by result
     */
    long countByResult(LauAuditLog.LauOperationResult result);

    /**
     * Get average processing time for operation type
     */
    @Query("SELECT AVG(l.processingTimeMs) FROM LauAuditLog l WHERE l.operationType = :operationType")
    Double getAverageProcessingTime(@Param("operationType") String operationType);

    /**
     * Find operations by user within date range
     */
    @Query("SELECT l FROM LauAuditLog l WHERE l.userId = :userId " +
           "AND l.timestamp BETWEEN :startDate AND :endDate " +
           "ORDER BY l.timestamp DESC")
    List<LauAuditLog> findUserOperationHistory(
            @Param("userId") String userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find unauthorized access attempts
     */
    @Query("SELECT l FROM LauAuditLog l WHERE l.result IN ('UNAUTHORIZED', 'DENIED') " +
           "ORDER BY l.timestamp DESC")
    List<LauAuditLog> findUnauthorizedAttempts();
}
