package com.banking.swift.dto;

import com.banking.swift.model.GpiStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GpiTrackingInfoResponse {

    private String uetr;
    private String swiftTransferReference;
    private GpiStatus currentStatus;
    private String statusDescription;

    private BigDecimal originalAmount;
    private BigDecimal finalAmount;
    private String currency;
    private BigDecimal totalCharges;
    private BigDecimal chargesPercentage;

    private String orderingCustomer;
    private String beneficiaryCustomer;
    private String originatingBankBic;
    private String beneficiaryBankBic;

    private Integer intermediaryCount;
    private String currentBankBic;

    private LocalDateTime initiatedAt;
    private LocalDateTime expectedCompletionAt;
    private LocalDateTime completedAt;
    private LocalDateTime lastUpdatedAt;

    private Long totalProcessingTimeSeconds;
    private Boolean isOverdue;
    private Boolean isActive;

    private String settlementMethod;
    private String rejectionReason;
    private String trackingNotes;
}
