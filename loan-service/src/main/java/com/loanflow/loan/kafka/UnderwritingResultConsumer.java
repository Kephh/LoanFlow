package com.loanflow.loan.kafka;

import com.loanflow.common.event.UnderwritingDecisionEvent;
import com.loanflow.loan.service.LoanApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UnderwritingResultConsumer {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingResultConsumer.class);

    private final LoanApplicationService loanService;

    public UnderwritingResultConsumer(LoanApplicationService loanService) {
        this.loanService = loanService;
    }

    @KafkaListener(
            topics = "underwriting.decision-made",
            groupId = "loan-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onUnderwritingDecision(UnderwritingDecisionEvent event) {
        log.info("Received underwriting decision: trackingNumber={}, decision={}, reason={}",
                event.trackingNumber(), event.decision(), event.decisionReason());

        try {
            loanService.applyUnderwritingDecision(event);
            log.info("Applied underwriting decision for trackingNumber={}", event.trackingNumber());
        } catch (Exception e) {
            log.error("Failed to apply underwriting decision for trackingNumber={}: {}",
                    event.trackingNumber(), e.getMessage(), e);
            throw e; // Re-throw so Spring Kafka's error handler can retry / send to DLQ
        }
    }
}
