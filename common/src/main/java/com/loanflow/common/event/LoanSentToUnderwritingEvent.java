package com.loanflow.common.event;

import java.math.BigDecimal;

/**
 * Published by loan-service when a loan officer sends an application to underwriting.
 * Consumed by underwriting-service to trigger evaluation.
 */
public record LoanSentToUnderwritingEvent(
        Long loanApplicationId,
        String trackingNumber,
        String borrowerName,
        BigDecimal requestedAmount,
        BigDecimal annualIncome,
        int creditScore,
        String employmentStatus,
        String loanType
) {}
