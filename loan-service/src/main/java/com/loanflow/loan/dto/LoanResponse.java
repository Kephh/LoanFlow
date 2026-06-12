package com.loanflow.loan.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanResponse(
        Long id,
        String trackingNumber,
        String borrowerName,
        String borrowerEmail,
        String loanType,
        BigDecimal requestedAmount,
        BigDecimal annualIncome,
        int creditScore,
        String employmentStatus,
        String status,
        Long assignedOfficerId,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {}
