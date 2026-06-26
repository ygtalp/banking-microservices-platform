package com.banking.swift.repository;

import com.banking.swift.model.GpiStatus;
import com.banking.swift.model.GpiTrackingInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface GpiTrackingInfoRepository extends JpaRepository<GpiTrackingInfo, Long> {

    /**
     * Find tracking info by UETR
     */
    Optional<GpiTrackingInfo> findByUetr(String uetr);

    /**
     * Find tracking info by SWIFT transfer reference
     */
    Optional<GpiTrackingInfo> findBySwiftTransferReference(String swiftTransferReference);

    /**
     * Find all tracking info with a specific status
     */
    List<GpiTrackingInfo> findByCurrentStatus(GpiStatus status);

    /**
     * Find all active tracking records
     */
    List<GpiTrackingInfo> findByIsActiveTrue();

    /**
     * Find overdue payments (active and past expected completion time)
     */
    @Query("SELECT g FROM GpiTrackingInfo g WHERE g.isActive = true " +
           "AND g.expectedCompletionAt < :now")
    List<GpiTrackingInfo> findOverduePayments(@Param("now") LocalDateTime now);

    /**
     * Find payments by beneficiary bank
     */
    List<GpiTrackingInfo> findByBeneficiaryBankBic(String beneficiaryBankBic);

    /**
     * Find payments by originating bank
     */
    List<GpiTrackingInfo> findByOriginatingBankBic(String originatingBankBic);

    /**
     * Find payments currently at a specific bank
     */
    List<GpiTrackingInfo> findByCurrentBankBic(String currentBankBic);

    /**
     * Find payments initiated within a date range
     */
    @Query("SELECT g FROM GpiTrackingInfo g WHERE g.initiatedAt BETWEEN :startDate AND :endDate")
    List<GpiTrackingInfo> findByInitiatedAtBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Count active payments
     */
    long countByIsActiveTrue();

    /**
     * Count payments by status
     */
    long countByCurrentStatus(GpiStatus status);

    /**
     * Find completed payments with high charges (above percentage threshold)
     */
    @Query("SELECT g FROM GpiTrackingInfo g WHERE g.currentStatus = 'ACCC' " +
           "AND (g.totalCharges / g.originalAmount * 100) > :chargesPercentage")
    List<GpiTrackingInfo> findHighChargePayments(@Param("chargesPercentage") Double chargesPercentage);

    /**
     * Get average processing time for completed payments (in seconds)
     */
    @Query(value = "SELECT AVG(EXTRACT(EPOCH FROM (g.completed_at - g.initiated_at))) " +
           "FROM gpi_tracking_info g WHERE g.current_status = 'ACCC' " +
           "AND g.completed_at IS NOT NULL", nativeQuery = true)
    Double getAverageProcessingTimeSeconds();

    /**
     * Get total value processed (completed payments)
     */
    @Query("SELECT SUM(g.finalAmount) FROM GpiTrackingInfo g " +
           "WHERE g.currentStatus = 'ACCC'")
    Double getTotalValueProcessed();
}
