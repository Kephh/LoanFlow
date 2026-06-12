package com.loanflow.underwriting.kafka;

import com.loanflow.common.event.LoanSentToUnderwritingEvent;
import com.loanflow.common.event.UnderwritingDecisionEvent;
import com.loanflow.underwriting.dto.UnderwritingResult;
import com.loanflow.underwriting.entity.UnderwritingRecord;
import com.loanflow.underwriting.repository.UnderwritingRecordRepository;
import com.loanflow.underwriting.service.UnderwritingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class LoanSubmittedConsumer {

    private static final Logger log = LoggerFactory.getLogger(LoanSubmittedConsumer.class);

    private final UnderwritingEngine engine;
    private final UnderwritingRecordRepository recordRepo;
    private final UnderwritingResultProducer resultProducer;

    public LoanSubmittedConsumer(UnderwritingEngine engine,
                                 UnderwritingRecordRepository recordRepo,
                                 UnderwritingResultProducer resultProducer) {
        this.engine = engine;
        this.recordRepo = recordRepo;
        this.resultProducer = resultProducer;
    }

    @KafkaListener(
            topics = "loan.sent-to-underwriting",
            groupId = "underwriting-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void onLoanSentToUnderwriting(LoanSentToUnderwritingEvent event) {
        log.info("Received loan for underwriting: trackingNumber={}, loanId={}",
                event.trackingNumber(), event.loanApplicationId());

        // Idempotency: skip if we've already evaluated this loan
        if (recordRepo.existsByLoanApplicationId(event.loanApplicationId())) {
            log.warn("Loan {} has already been evaluated. Skipping duplicate.", event.trackingNumber());
            return;
        }

        // Run the evaluation
        UnderwritingResult result = engine.evaluate(event);

        // Persist the record in our own DB
        UnderwritingRecord record = new UnderwritingRecord(
                event.loanApplicationId(),
                event.trackingNumber(),
                event.borrowerName(),
                event.requestedAmount(),
                event.annualIncome(),
                event.creditScore(),
                result.dtiRatio(),
                BigDecimal.valueOf(result.riskScore()),
                result.decision(),
                result.reason(),
                "SYSTEM"
        );
        recordRepo.save(record);

        log.info("Underwriting evaluation complete for {}: decision={}, riskScore={}, dtiRatio={}",
                event.trackingNumber(), result.decision(), result.riskScore(), result.dtiRatio());

        // Publish decision back to loan-service
        UnderwritingDecisionEvent decisionEvent = new UnderwritingDecisionEvent(
                event.loanApplicationId(),
                event.trackingNumber(),
                result.decision().name(),
                result.reason(),
                result.dtiRatio(),
                BigDecimal.valueOf(result.riskScore()),
                Instant.now()
        );
        resultProducer.publishDecision(decisionEvent);
    }
}
