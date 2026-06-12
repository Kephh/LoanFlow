package com.loanflow.loan.enums;

public enum LoanStatus {
    SUBMITTED,
    IN_REVIEW,
    UNDERWRITING,
    APPROVED,
    DENIED,
    REFERRED;

    /**
     * Returns true if this status is a terminal state (no further transitions allowed).
     */
    public boolean isTerminal() {
        return this == APPROVED || this == DENIED || this == REFERRED;
    }
}
