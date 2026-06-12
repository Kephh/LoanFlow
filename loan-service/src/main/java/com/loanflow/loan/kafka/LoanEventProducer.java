package com.loanflow.loan.kafka;

import com.loanflow.common.event.LoanSentToUnderwritingEvent;
import com.loanflow.common.event.LoanSubmittedEvent;
import com.loanflow.loan.entity.LoanApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Component
public class LoanEventProducer {

    private static final Logger log = LoggerFactory.getLogger(LoanEventProducer.class);

    public static final String TOPIC_LOAN_SUBMITTED = "loan.submitted";
    public static final String TOPIC_SENT_TO_UNDERWRITING = "loan.sent-to-underwriting";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public LoanEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendLoanSubmittedEvent(LoanApplication app) {
        LoanSubmittedEvent event = new LoanSubmittedEvent(
                app.getId(),
                app.getTrackingNumber(),
                app.getBorrowerEmail(),
                app.getLoanType().name(),
                app.getRequestedAmount(),
                Instant.now()
        );

        send(TOPIC_LOAN_SUBMITTED, app.getTrackingNumber(), event);
    }

    public void sendToUnderwritingEvent(LoanApplication app) {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                app.getId(),
                app.getTrackingNumber(),
                app.getBorrowerName(),
                app.getRequestedAmount(),
                app.getAnnualIncome(),
                app.getCreditScore(),
                app.getEmploymentStatus(),
                app.getLoanType().name()
        );

        send(TOPIC_SENT_TO_UNDERWRITING, app.getTrackingNumber(), event);
    }

    private void send(String topic, String key, Object event) {
        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send event to topic={}, key={}: {}", topic, key, ex.getMessage(), ex);
            } else {
                log.info("Sent event to topic={}, key={}, partition={}, offset={}",
                        topic, key,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
