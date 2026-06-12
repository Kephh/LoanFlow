package com.loanflow.underwriting.kafka;

import com.loanflow.common.event.UnderwritingDecisionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class UnderwritingResultProducer {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingResultProducer.class);
    public static final String TOPIC_DECISION_MADE = "underwriting.decision-made";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public UnderwritingResultProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishDecision(UnderwritingDecisionEvent event) {
        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(TOPIC_DECISION_MADE, event.trackingNumber(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish underwriting decision for {}: {}",
                        event.trackingNumber(), ex.getMessage(), ex);
            } else {
                log.info("Published underwriting decision for {} to partition={}, offset={}",
                        event.trackingNumber(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
