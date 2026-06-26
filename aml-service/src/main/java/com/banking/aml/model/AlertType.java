package com.banking.aml.model;

public enum AlertType {
    SANCTIONS_MATCH,        // Match with sanctions list
    SANCTION_MATCH,         // Alias for sanctions match
    VELOCITY_ALERT,         // High transaction velocity
    STRUCTURING,            // Potential structuring (amounts just below threshold)
    ROUND_AMOUNT,           // Unusual round amount pattern
    DAILY_LIMIT_EXCEEDED,   // Daily transaction limit exceeded
    PATTERN_ANOMALY,        // Unusual transaction pattern
    UNUSUAL_PATTERN,        // Unusual transaction pattern (alias)
    HIGH_RISK_COUNTRY,      // Transaction to/from high-risk country
    HIGH_RISK_CUSTOMER,     // High-risk customer alert
    PEP_INVOLVEMENT,        // Politically Exposed Person involved
    DORMANT_ACCOUNT,        // Sudden activity on dormant account
    RAPID_MOVEMENT,         // Rapid movement of funds
    SUSPICIOUS_TRANSACTION  // Suspicious transaction detected
}
