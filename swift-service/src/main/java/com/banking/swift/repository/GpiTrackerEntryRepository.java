package com.banking.swift.repository;

import com.banking.swift.model.GpiStatus;
import com.banking.swift.model.GpiTrackerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GpiTrackerEntryRepository extends JpaRepository<GpiTrackerEntry, Long> {

    /**
     * Find all entries for a specific payment (UETR)
     * Ordered by sequence number to show the payment path
     */
    List<GpiTrackerEntry> findByUetrOrderBySequenceNumberAsc(String uetr);

    /**
     * Find specific hop in payment chain
     */
    Optional<GpiTrackerEntry> findByUetrAndSequenceNumber(String uetr, Integer sequenceNumber);

    /**
     * Find latest entry for a payment (highest sequence number)
     */
    @Query("SELECT e FROM GpiTrackerEntry e WHERE e.uetr = :uetr " +
           "ORDER BY e.sequenceNumber DESC")
    Optional<GpiTrackerEntry> findLatestEntryByUetr(@Param("uetr") String uetr);

    /**
     * Find all entries at a specific bank
     */
    List<GpiTrackerEntry> findByBankBic(String bankBic);

    /**
     * Find entries by status
     */
    List<GpiTrackerEntry> findByStatus(GpiStatus status);

    /**
     * Find final destination entries (beneficiary bank)
     */
    List<GpiTrackerEntry> findByIsFinalDestinationTrue();

    /**
     * Find entries that exceeded SLA
     */
    @Query("SELECT e FROM GpiTrackerEntry e WHERE e.actualCompletion IS NOT NULL " +
           "AND e.expectedCompletion IS NOT NULL " +
           "AND e.actualCompletion > e.expectedCompletion")
    List<GpiTrackerEntry> findOverdueEntries();

    /**
     * Count hops for a payment
     */
    long countByUetr(String uetr);

    /**
     * Get average number of hops across all payments
     */
    @Query("SELECT AVG(hopCounts) FROM (SELECT COUNT(e) as hopCounts FROM GpiTrackerEntry e GROUP BY e.uetr) as subquery")
    Double getAverageHopCount();

    /**
     * Find entries with charges deducted
     */
    @Query("SELECT e FROM GpiTrackerEntry e WHERE e.chargesDeducted IS NOT NULL " +
           "AND e.chargesDeducted > 0")
    List<GpiTrackerEntry> findEntriesWithCharges();

    /**
     * Get total charges deducted for a payment
     */
    @Query("SELECT SUM(e.chargesDeducted) FROM GpiTrackerEntry e WHERE e.uetr = :uetr")
    Double getTotalChargesByUetr(@Param("uetr") String uetr);

    /**
     * Find all intermediary banks (excluding first and last in chain)
     */
    @Query("SELECT DISTINCT e.bankBic FROM GpiTrackerEntry e " +
           "WHERE e.sequenceNumber > 0 AND e.isFinalDestination = false")
    List<String> findAllIntermediaryBankBics();
}
