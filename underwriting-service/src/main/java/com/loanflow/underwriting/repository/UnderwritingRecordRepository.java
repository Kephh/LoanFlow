package com.loanflow.underwriting.repository;

import com.loanflow.underwriting.entity.UnderwritingRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UnderwritingRecordRepository extends JpaRepository<UnderwritingRecord, Long> {

    Optional<UnderwritingRecord> findByLoanApplicationId(Long loanApplicationId);

    boolean existsByLoanApplicationId(Long loanApplicationId);
}
