package com.loanflow.loan.repository;

import com.loanflow.loan.entity.LoanApplication;
import com.loanflow.loan.enums.LoanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    Page<LoanApplication> findByStatus(LoanStatus status, Pageable pageable);

    Page<LoanApplication> findByBorrowerId(Long borrowerId, Pageable pageable);

    long countByTrackingNumberStartingWith(String prefix);
}
