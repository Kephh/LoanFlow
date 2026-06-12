package com.loanflow.underwriting.dto;

import com.loanflow.underwriting.enums.Decision;
import java.math.BigDecimal;

/**
 * Internal result from the underwriting engine evaluation.
 */
public record UnderwritingResult(
        Decision decision,
        int riskScore,
        BigDecimal dtiRatio,
        String reason
) {}
