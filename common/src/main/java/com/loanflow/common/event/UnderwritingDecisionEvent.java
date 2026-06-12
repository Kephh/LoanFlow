package com.loanflow.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published by underwriting-service after evaluating a loan application.
 * Consumed by loan-service to update the application status.
 */
public record UnderwritingDecisionEvent(
        Long loanApplicationId,
        String trackingNumber,
        String decision,
        String decisionReason,
        BigDecimal dtiRatio,
        BigDecimal riskScore,
        Instant decidedAt
) {}
