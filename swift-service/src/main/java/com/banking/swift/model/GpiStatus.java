package com.banking.swift.model;

/**
 * SWIFT GPI (Global Payments Innovation) Status Codes
 *
 * These status codes represent the lifecycle of a GPI-tracked payment
 * as it moves through the correspondent banking chain.
 */
public enum GpiStatus {

    /**
     * ACSP - Accepted Settlement in Process
     * Payment instruction has been received and is being processed
     */
    ACSP("Accepted Settlement in Process"),

    /**
     * ACSC - Accepted Settlement Completed (Credits to debtor's account)
     * Debtor's account has been debited
     */
    ACSC("Accepted Settlement Completed - Debtor"),

    /**
     * ACCC - Accepted Settlement Completed (Credits to creditor's account)
     * Creditor's account has been credited (final status - payment complete)
     */
    ACCC("Accepted Settlement Completed - Creditor"),

    /**
     * ACCP - Accepted Customer Payment
     * Payment has been accepted for processing
     */
    ACCP("Accepted Customer Payment"),

    /**
     * RJCT - Rejected
     * Payment has been rejected (final status)
     */
    RJCT("Rejected"),

    /**
     * PDNG - Pending
     * Payment is pending further action
     */
    PDNG("Pending"),

    /**
     * CANC - Cancelled
     * Payment has been cancelled
     */
    CANC("Cancelled");

    private final String description;

    GpiStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Check if this is a final status (payment journey complete)
     */
    public boolean isFinal() {
        return this == ACCC || this == RJCT || this == CANC;
    }

    /**
     * Check if payment is successful
     */
    public boolean isSuccessful() {
        return this == ACCC;
    }
}
