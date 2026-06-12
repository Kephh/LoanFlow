package com.loanflow.loan.dto;

import java.time.Instant;

public record StatusHistoryResponse(
        String previousStatus,
        String newStatus,
        Long changedBy,
        String changeReason,
        Instant createdAt
) {}
