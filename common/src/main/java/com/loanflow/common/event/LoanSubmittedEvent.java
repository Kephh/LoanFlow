package com.loanflow.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published by loan-service when a borrower submits a new application.
 * Used for audit logging by any consumer interested in submission events.
 */
public record LoanSubmittedEvent(
        Long loanApplicationId,
        String trackingNumber,
        String borrowerEmail,
        String loanType,
        BigDecimal requestedAmount,
        Instant submittedAt
) {}
