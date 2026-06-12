package com.loanflow.loan.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateLoanRequest(
        @NotNull(message = "Loan type is required")
        @Pattern(regexp = "PERSONAL|MORTGAGE|AUTO|BUSINESS",
                 message = "Loan type must be PERSONAL, MORTGAGE, AUTO, or BUSINESS")
        String loanType,

        @NotNull(message = "Requested amount is required")
        @DecimalMin(value = "1000.00", message = "Minimum loan amount is $1,000")
        @DecimalMax(value = "10000000.00", message = "Maximum loan amount is $10,000,000")
        BigDecimal requestedAmount,

        @NotNull(message = "Annual income is required")
        @DecimalMin(value = "0.01", message = "Annual income must be positive")
        BigDecimal annualIncome,

        @Min(value = 300, message = "Credit score must be at least 300")
        @Max(value = 850, message = "Credit score cannot exceed 850")
        int creditScore,

        @NotBlank(message = "Employment status is required")
        @Pattern(regexp = "EMPLOYED|SELF_EMPLOYED|PART_TIME|UNEMPLOYED|RETIRED",
                 message = "Employment status must be EMPLOYED, SELF_EMPLOYED, PART_TIME, UNEMPLOYED, or RETIRED")
        String employmentStatus
) {}
