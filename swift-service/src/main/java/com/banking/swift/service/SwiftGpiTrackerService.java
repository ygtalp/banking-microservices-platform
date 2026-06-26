package com.banking.swift.service;

import com.banking.swift.model.*;
import com.banking.swift.repository.GpiTrackerEntryRepository;
import com.banking.swift.repository.GpiTrackingInfoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * SWIFT GPI Tracker Service
 *
 * Provides real-time tracking of SWIFT payments through the GPI (Global Payments Innovation) network.
 * Tracks payments end-to-end using UETR (Unique End-to-End Transaction Reference).
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SwiftGpiTrackerService {

    private final GpiTrackingInfoRepository gpiTrackingInfoRepository;
    private final GpiTrackerEntryRepository gpiTrackerEntryRepository;

    /**
     * Initialize GPI tracking for a SWIFT transfer
     */
    @CacheEvict(value = {"gpi-tracking", "gpi-entries"}, allEntries = true)
    public GpiTrackingInfo initializeTracking(SwiftTransfer transfer) {
        log.info("Initializing GPI tracking for transfer: {}", transfer.getTransactionReference());

        // Generate UETR if not present
        String uetr = transfer.getUetr();
        if (uetr == null) {
            uetr = generateUetr();
            transfer.setUetr(uetr);
            transfer.setGpiEnabled(true);
        }

        // Create tracking info
        GpiTrackingInfo trackingInfo = GpiTrackingInfo.builder()
                .uetr(uetr)
                .swiftTransferReference(transfer.getTransactionReference())
                .currentStatus(GpiStatus.ACSP) // Accepted Settlement in Process
                .originalAmount(transfer.getAmount())
                .finalAmount(transfer.getAmount())
                .currency(transfer.getCurrency())
                .totalCharges(BigDecimal.ZERO)
                .orderingCustomer(transfer.getOrderingCustomerName())
                .beneficiaryCustomer(transfer.getBeneficiaryName())
                .originatingBankBic(transfer.getSenderBic())
                .beneficiaryBankBic(transfer.getBeneficiaryBankBic())
                .intermediaryCount(0)
                .currentBankBic(transfer.getSenderBic())
                .initiatedAt(LocalDateTime.now())
                .expectedCompletionAt(calculateExpectedCompletion(transfer))
                .settlementMethod("INDA") // Intermediated payment
                .isActive(true)
                .build();

        GpiTrackingInfo savedTracking = gpiTrackingInfoRepository.save(trackingInfo);

        // Create first tracker entry (originating bank)
        createTrackerEntry(uetr, 0, transfer.getSenderBic(), transfer.getSenderName(),
                extractCountryFromBic(transfer.getSenderBic()),
                GpiStatus.ACSP, transfer.getAmount(), transfer.getCurrency(), false);

        log.info("GPI tracking initialized: UETR={}, Transfer={}", uetr, transfer.getTransactionReference());

        return savedTracking;
    }

    /**
     * Update tracking status
     */
    @CacheEvict(value = {"gpi-tracking", "gpi-entries"}, allEntries = true)
    public GpiTrackingInfo updateStatus(String uetr, GpiStatus newStatus, String currentBankBic) {
        log.info("Updating GPI status: UETR={}, Status={}, Bank={}", uetr, newStatus, currentBankBic);

        GpiTrackingInfo trackingInfo = gpiTrackingInfoRepository.findByUetr(uetr)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for UETR: " + uetr));

        trackingInfo.updateStatus(newStatus);
        trackingInfo.setCurrentBankBic(currentBankBic);

        return gpiTrackingInfoRepository.save(trackingInfo);
    }

    /**
     * Add tracker entry (payment hop through intermediary bank)
     */
    @CacheEvict(value = {"gpi-tracking", "gpi-entries"}, allEntries = true)
    public GpiTrackerEntry addTrackerEntry(String uetr, String bankBic, String bankName,
                                            GpiStatus status, BigDecimal amount, String currency,
                                            BigDecimal chargesDeducted, boolean isFinalDestination) {

        // Get current hop count
        long currentHops = gpiTrackerEntryRepository.countByUetr(uetr);
        int sequenceNumber = (int) currentHops;

        String countryCode = extractCountryFromBic(bankBic);

        GpiTrackerEntry entry = createTrackerEntry(uetr, sequenceNumber, bankBic, bankName,
                countryCode, status, amount, currency, isFinalDestination);

        // Update tracking info
        GpiTrackingInfo trackingInfo = gpiTrackingInfoRepository.findByUetr(uetr)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for UETR: " + uetr));

        trackingInfo.setIntermediaryCount(sequenceNumber);
        trackingInfo.setCurrentBankBic(bankBic);

        if (chargesDeducted != null && chargesDeducted.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal currentCharges = trackingInfo.getTotalCharges();
            trackingInfo.setTotalCharges(currentCharges.add(chargesDeducted));
            trackingInfo.setFinalAmount(trackingInfo.getFinalAmount().subtract(chargesDeducted));
        }

        gpiTrackingInfoRepository.save(trackingInfo);

        log.info("GPI tracker entry added: UETR={}, Bank={}, Sequence={}", uetr, bankBic, sequenceNumber);

        return entry;
    }

    /**
     * Get full payment path (all hops)
     */
    @Cacheable(value = "gpi-entries", key = "#uetr")
    public List<GpiTrackerEntry> getPaymentPath(String uetr) {
        log.debug("Retrieving payment path for UETR: {}", uetr);
        return gpiTrackerEntryRepository.findByUetrOrderBySequenceNumberAsc(uetr);
    }

    /**
     * Get tracking info by UETR
     */
    @Cacheable(value = "gpi-tracking", key = "#uetr")
    public GpiTrackingInfo getTrackingInfo(String uetr) {
        log.debug("Retrieving tracking info for UETR: {}", uetr);
        return gpiTrackingInfoRepository.findByUetr(uetr)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for UETR: " + uetr));
    }

    /**
     * Get tracking info by SWIFT transfer reference
     */
    @Cacheable(value = "gpi-tracking", key = "'ref:' + #swiftTransferReference")
    public GpiTrackingInfo getTrackingInfoByTransferReference(String swiftTransferReference) {
        log.debug("Retrieving tracking info for transfer reference: {}", swiftTransferReference);
        return gpiTrackingInfoRepository.findBySwiftTransferReference(swiftTransferReference)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for transfer: " + swiftTransferReference));
    }

    /**
     * Get all active trackings
     */
    public List<GpiTrackingInfo> getActiveTrackings() {
        return gpiTrackingInfoRepository.findByIsActiveTrue();
    }

    /**
     * Get overdue payments
     */
    public List<GpiTrackingInfo> getOverduePayments() {
        return gpiTrackingInfoRepository.findOverduePayments(LocalDateTime.now());
    }

    /**
     * Complete tracking (payment reached beneficiary)
     */
    @CacheEvict(value = {"gpi-tracking", "gpi-entries"}, allEntries = true)
    public GpiTrackingInfo completeTracking(String uetr, BigDecimal finalAmount) {
        log.info("Completing GPI tracking: UETR={}, Final Amount={}", uetr, finalAmount);

        GpiTrackingInfo trackingInfo = gpiTrackingInfoRepository.findByUetr(uetr)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for UETR: " + uetr));

        trackingInfo.updateStatus(GpiStatus.ACCC); // Accepted Settlement Completed - Creditor
        trackingInfo.setFinalAmount(finalAmount);
        trackingInfo.setIsActive(false);

        return gpiTrackingInfoRepository.save(trackingInfo);
    }

    /**
     * Reject tracking (payment failed)
     */
    @CacheEvict(value = {"gpi-tracking", "gpi-entries"}, allEntries = true)
    public GpiTrackingInfo rejectTracking(String uetr, String reason) {
        log.info("Rejecting GPI tracking: UETR={}, Reason={}", uetr, reason);

        GpiTrackingInfo trackingInfo = gpiTrackingInfoRepository.findByUetr(uetr)
                .orElseThrow(() -> new RuntimeException("GPI tracking not found for UETR: " + uetr));

        trackingInfo.updateStatus(GpiStatus.RJCT); // Rejected
        trackingInfo.setRejectionReason(reason);
        trackingInfo.setIsActive(false);

        return gpiTrackingInfoRepository.save(trackingInfo);
    }

    /**
     * Get tracking statistics
     */
    public GpiTrackingStatistics getStatistics() {
        long activeCount = gpiTrackingInfoRepository.countByIsActiveTrue();
        long completedCount = gpiTrackingInfoRepository.countByCurrentStatus(GpiStatus.ACCC);
        long rejectedCount = gpiTrackingInfoRepository.countByCurrentStatus(GpiStatus.RJCT);
        long overdueCount = gpiTrackingInfoRepository.findOverduePayments(LocalDateTime.now()).size();

        Double avgProcessingTime = gpiTrackingInfoRepository.getAverageProcessingTimeSeconds();
        Double totalValueProcessed = gpiTrackingInfoRepository.getTotalValueProcessed();
        Double avgHopCount = gpiTrackerEntryRepository.getAverageHopCount();

        return GpiTrackingStatistics.builder()
                .activePaymentsCount(activeCount)
                .completedPaymentsCount(completedCount)
                .rejectedPaymentsCount(rejectedCount)
                .overduePaymentsCount(overdueCount)
                .averageProcessingTimeSeconds(avgProcessingTime != null ? avgProcessingTime : 0.0)
                .totalValueProcessed(BigDecimal.valueOf(totalValueProcessed != null ? totalValueProcessed : 0.0))
                .averageHopCount(avgHopCount != null ? avgHopCount : 0.0)
                .build();
    }

    // Helper methods

    private GpiTrackerEntry createTrackerEntry(String uetr, int sequenceNumber, String bankBic,
                                                String bankName, String countryCode, GpiStatus status,
                                                BigDecimal amount, String currency, boolean isFinalDestination) {
        GpiTrackerEntry entry = GpiTrackerEntry.builder()
                .uetr(uetr)
                .sequenceNumber(sequenceNumber)
                .bankBic(bankBic)
                .bankName(bankName)
                .bankCountry(countryCode)
                .status(status)
                .timestamp(LocalDateTime.now())
                .amount(amount)
                .currency(currency)
                .chargesDeducted(BigDecimal.ZERO)
                .expectedCompletion(LocalDateTime.now().plusHours(2)) // 2-hour SLA per hop
                .isFinalDestination(isFinalDestination)
                .build();

        return gpiTrackerEntryRepository.save(entry);
    }

    private String generateUetr() {
        // Generate UETR in UUID format (36 characters with hyphens)
        return UUID.randomUUID().toString();
    }

    private String extractCountryFromBic(String bic) {
        // BIC format: AAAABBCCXXX (4 bank code + 2 country + 2 location + 3 branch)
        if (bic != null && bic.length() >= 6) {
            return bic.substring(4, 6);
        }
        return "XX";
    }

    private LocalDateTime calculateExpectedCompletion(SwiftTransfer transfer) {
        // Standard SWIFT transfer: 2-3 business days
        // GPI transfer: Same business day to 24 hours
        return LocalDateTime.now().plusHours(24);
    }

    // Statistics DTO
    @lombok.Builder
    @lombok.Data
    public static class GpiTrackingStatistics {
        private Long activePaymentsCount;
        private Long completedPaymentsCount;
        private Long rejectedPaymentsCount;
        private Long overduePaymentsCount;
        private Double averageProcessingTimeSeconds;
        private BigDecimal totalValueProcessed;
        private Double averageHopCount;
    }
}
