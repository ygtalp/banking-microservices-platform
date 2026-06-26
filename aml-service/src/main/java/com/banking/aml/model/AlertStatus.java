package com.banking.aml.model;

public enum AlertStatus {
    OPEN,                // Alert created, awaiting review
    UNDER_REVIEW,        // Alert being investigated
    UNDER_INVESTIGATION, // Alert under active investigation
    ESCALATED,           // Alert escalated to compliance team
    CLEARED,             // Alert cleared after review
    FALSE_POSITIVE,      // Alert determined to be false positive
    FILED_SAR,           // Suspicious Activity Report filed
    CLOSED               // Alert closed (not suspicious)
}
