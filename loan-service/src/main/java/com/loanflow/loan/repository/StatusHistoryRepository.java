package com.loanflow.loan.repository;

import com.loanflow.loan.entity.LoanStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<LoanStatusHistory, Long> {

    List<LoanStatusHistory> findByLoanApplicationIdOrderByCreatedAtAsc(Long loanApplicationId);
}
