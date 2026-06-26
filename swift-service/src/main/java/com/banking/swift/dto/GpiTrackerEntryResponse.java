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
public class GpiTrackerEntryResponse {

    private String uetr;
    private Integer sequenceNumber;

    private String bankBic;
    private String bankName;
    private String bankCountry;

    private GpiStatus status;
    private String statusDescription;

    private LocalDateTime timestamp;
    private BigDecimal amount;
    private String currency;
    private BigDecimal chargesDeducted;

    private LocalDateTime expectedCompletion;
    private LocalDateTime actualCompletion;
    private Long processingTimeSeconds;
    private Boolean isOverdue;

    private String reasonCode;
    private String narrative;
    private Boolean isFinalDestination;
}
