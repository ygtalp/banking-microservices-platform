package com.banking.swift.controller;

import com.banking.swift.dto.GpiTrackerEntryResponse;
import com.banking.swift.dto.GpiTrackingInfoResponse;
import com.banking.swift.model.GpiTrackerEntry;
import com.banking.swift.model.GpiTrackingInfo;
import com.banking.swift.service.SwiftGpiTrackerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * SWIFT GPI Tracker Controller
 *
 * REST API for real-time tracking of SWIFT GPI (Global Payments Innovation) payments.
 * Provides visibility into payment status, routing, and processing times.
 */
@RestController
@RequestMapping("/swift/gpi")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "SWIFT GPI Tracker", description = "Real-time payment tracking via SWIFT GPI network")
@SecurityRequirement(name = "bearer-jwt")
public class SwiftGpiController {

    private final SwiftGpiTrackerService gpiTrackerService;

    /**
     * Track payment by UETR
     */
    @GetMapping("/track/{uetr}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Track payment by UETR",
               description = "Get real-time tracking information for a payment using its Unique End-to-End Transaction Reference (UETR)")
    public ResponseEntity<GpiTrackingInfoResponse> trackPaymentByUetr(@PathVariable("uetr") String uetr) {
        log.info("Tracking payment by UETR: {}", uetr);

        GpiTrackingInfo trackingInfo = gpiTrackerService.getTrackingInfo(uetr);
        GpiTrackingInfoResponse response = mapToTrackingInfoResponse(trackingInfo);

        return ResponseEntity.ok(response);
    }

    /**
     * Track payment by SWIFT transfer reference
     */
    @GetMapping("/track/reference/{transferReference}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Track payment by transfer reference",
               description = "Get tracking information using the SWIFT transfer reference number")
    public ResponseEntity<GpiTrackingInfoResponse> trackPaymentByReference(
            @PathVariable("transferReference") String transferReference) {
        log.info("Tracking payment by reference: {}", transferReference);

        GpiTrackingInfo trackingInfo = gpiTrackerService.getTrackingInfoByTransferReference(transferReference);
        GpiTrackingInfoResponse response = mapToTrackingInfoResponse(trackingInfo);

        return ResponseEntity.ok(response);
    }

    /**
     * Get payment path (all hops through intermediary banks)
     */
    @GetMapping("/path/{uetr}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get payment path",
               description = "Retrieve the complete payment journey showing all intermediary banks and timestamps")
    public ResponseEntity<List<GpiTrackerEntryResponse>> getPaymentPath(@PathVariable("uetr") String uetr) {
        log.info("Retrieving payment path for UETR: {}", uetr);

        List<GpiTrackerEntry> entries = gpiTrackerService.getPaymentPath(uetr);
        List<GpiTrackerEntryResponse> response = entries.stream()
                .map(this::mapToTrackerEntryResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Get all active trackings
     */
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get active payments",
               description = "Retrieve all payments currently being tracked (not yet completed)")
    public ResponseEntity<List<GpiTrackingInfoResponse>> getActiveTrackings() {
        log.info("Retrieving all active GPI trackings");

        List<GpiTrackingInfo> trackings = gpiTrackerService.getActiveTrackings();
        List<GpiTrackingInfoResponse> response = trackings.stream()
                .map(this::mapToTrackingInfoResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Get overdue payments
     */
    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get overdue payments",
               description = "Retrieve payments that have exceeded their expected completion time")
    public ResponseEntity<List<GpiTrackingInfoResponse>> getOverduePayments() {
        log.info("Retrieving overdue GPI trackings");

        List<GpiTrackingInfo> trackings = gpiTrackerService.getOverduePayments();
        List<GpiTrackingInfoResponse> response = trackings.stream()
                .map(this::mapToTrackingInfoResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Get GPI tracking statistics
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get tracking statistics",
               description = "Retrieve aggregate statistics for all GPI-tracked payments")
    public ResponseEntity<SwiftGpiTrackerService.GpiTrackingStatistics> getStatistics() {
        log.info("Retrieving GPI tracking statistics");

        SwiftGpiTrackerService.GpiTrackingStatistics stats = gpiTrackerService.getStatistics();
        return ResponseEntity.ok(stats);
    }

    // Mapping methods

    private GpiTrackingInfoResponse mapToTrackingInfoResponse(GpiTrackingInfo info) {
        return GpiTrackingInfoResponse.builder()
                .uetr(info.getUetr())
                .swiftTransferReference(info.getSwiftTransferReference())
                .currentStatus(info.getCurrentStatus())
                .statusDescription(info.getCurrentStatus().getDescription())
                .originalAmount(info.getOriginalAmount())
                .finalAmount(info.getFinalAmount())
                .currency(info.getCurrency())
                .totalCharges(info.getTotalCharges())
                .chargesPercentage(info.getChargesPercentage())
                .orderingCustomer(info.getOrderingCustomer())
                .beneficiaryCustomer(info.getBeneficiaryCustomer())
                .originatingBankBic(info.getOriginatingBankBic())
                .beneficiaryBankBic(info.getBeneficiaryBankBic())
                .intermediaryCount(info.getIntermediaryCount())
                .currentBankBic(info.getCurrentBankBic())
                .initiatedAt(info.getInitiatedAt())
                .expectedCompletionAt(info.getExpectedCompletionAt())
                .completedAt(info.getCompletedAt())
                .lastUpdatedAt(info.getLastUpdatedAt())
                .totalProcessingTimeSeconds(info.getTotalProcessingTimeSeconds())
                .isOverdue(info.isOverdue())
                .isActive(info.getIsActive())
                .settlementMethod(info.getSettlementMethod())
                .rejectionReason(info.getRejectionReason())
                .trackingNotes(info.getTrackingNotes())
                .build();
    }

    private GpiTrackerEntryResponse mapToTrackerEntryResponse(GpiTrackerEntry entry) {
        return GpiTrackerEntryResponse.builder()
                .uetr(entry.getUetr())
                .sequenceNumber(entry.getSequenceNumber())
                .bankBic(entry.getBankBic())
                .bankName(entry.getBankName())
                .bankCountry(entry.getBankCountry())
                .status(entry.getStatus())
                .statusDescription(entry.getStatus().getDescription())
                .timestamp(entry.getTimestamp())
                .amount(entry.getAmount())
                .currency(entry.getCurrency())
                .chargesDeducted(entry.getChargesDeducted())
                .expectedCompletion(entry.getExpectedCompletion())
                .actualCompletion(entry.getActualCompletion())
                .processingTimeSeconds(entry.getProcessingTimeSeconds())
                .isOverdue(entry.isOverdue())
                .reasonCode(entry.getReasonCode())
                .narrative(entry.getNarrative())
                .isFinalDestination(entry.getIsFinalDestination())
                .build();
    }
}
