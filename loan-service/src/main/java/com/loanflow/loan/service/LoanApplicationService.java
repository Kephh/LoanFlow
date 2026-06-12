package com.loanflow.loan.service;

import com.loanflow.common.event.UnderwritingDecisionEvent;
import com.loanflow.common.exception.BusinessException;
import com.loanflow.common.security.JwtClaims;
import com.loanflow.loan.dto.CreateLoanRequest;
import com.loanflow.loan.dto.LoanResponse;
import com.loanflow.loan.dto.StatusHistoryResponse;
import com.loanflow.loan.entity.LoanApplication;
import com.loanflow.loan.entity.LoanStatusHistory;
import com.loanflow.loan.enums.LoanStatus;
import com.loanflow.loan.enums.LoanType;
import com.loanflow.loan.kafka.LoanEventProducer;
import com.loanflow.loan.repository.LoanApplicationRepository;
import com.loanflow.loan.repository.StatusHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class LoanApplicationService {

    private static final Logger log = LoggerFactory.getLogger(LoanApplicationService.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final LoanApplicationRepository loanRepo;
    private final StatusHistoryRepository historyRepo;
    private final LoanEventProducer kafkaProducer;
    private final ApplicationEventPublisher eventPublisher;

    public LoanApplicationService(LoanApplicationRepository loanRepo,
                                   StatusHistoryRepository historyRepo,
                                   LoanEventProducer kafkaProducer,
                                   ApplicationEventPublisher eventPublisher) {
        this.loanRepo = loanRepo;
        this.historyRepo = historyRepo;
        this.kafkaProducer = kafkaProducer;
        this.eventPublisher = eventPublisher;
    }

    // ---- Commands ----

    @Transactional
    public LoanResponse submitApplication(CreateLoanRequest request, JwtClaims borrower) {
        String trackingNumber = generateTrackingNumber();

        LoanApplication app = LoanApplication.create(
                trackingNumber,
                borrower.userId(),
                borrower.email(),
                borrower.email(), // borrowerName — using email as placeholder; in production you'd fetch from a profile service
                LoanType.valueOf(request.loanType()),
                request.requestedAmount(),
                request.annualIncome(),
                request.creditScore(),
                request.employmentStatus()
        );

        app = loanRepo.save(app);

        recordHistory(app.getId(), null, LoanStatus.SUBMITTED, borrower.userId(), "Application submitted");

        // Publish Spring internal event → Kafka send happens AFTER_COMMIT
        final LoanApplication savedApp = app;
        eventPublisher.publishEvent(new LoanSubmittedInternalEvent(savedApp));

        log.info("Loan application submitted: trackingNumber={}, borrowerId={}", trackingNumber, borrower.userId());
        return toResponse(app);
    }

    @Transactional
    public LoanResponse assignForReview(Long loanId, JwtClaims officer) {
        LoanApplication app = findOrThrow(loanId);

        if (app.getStatus() != LoanStatus.SUBMITTED) {
            throw new BusinessException(
                    "Cannot review: application is in " + app.getStatus() + " status, expected SUBMITTED",
                    HttpStatus.CONFLICT);
        }

        app.assignForReview(officer.userId());
        recordHistory(app.getId(), LoanStatus.SUBMITTED, LoanStatus.IN_REVIEW, officer.userId(),
                "Assigned to officer: " + officer.email());

        log.info("Loan {} assigned for review by officer {}", app.getTrackingNumber(), officer.email());
        return toResponse(app);
    }

    @Transactional
    public LoanResponse sendToUnderwriting(Long loanId, JwtClaims officer) {
        LoanApplication app = findOrThrow(loanId);

        if (app.getStatus() != LoanStatus.IN_REVIEW) {
            throw new BusinessException(
                    "Cannot send to underwriting: application is in " + app.getStatus() + " status, expected IN_REVIEW",
                    HttpStatus.CONFLICT);
        }

        if (!officer.userId().equals(app.getAssignedOfficerId())) {
            throw new BusinessException(
                    "Only the assigned officer can send this application to underwriting",
                    HttpStatus.FORBIDDEN);
        }

        app.sendToUnderwriting();
        recordHistory(app.getId(), LoanStatus.IN_REVIEW, LoanStatus.UNDERWRITING, officer.userId(),
                "Sent to underwriting for evaluation");

        // Kafka event after commit
        final LoanApplication savedApp = app;
        eventPublisher.publishEvent(new LoanSentToUnderwritingInternalEvent(savedApp));

        log.info("Loan {} sent to underwriting by officer {}", app.getTrackingNumber(), officer.email());
        return toResponse(app);
    }

    @Transactional
    public void applyUnderwritingDecision(UnderwritingDecisionEvent event) {
        LoanApplication app = loanRepo.findById(event.loanApplicationId())
                .orElseThrow(() -> new BusinessException(
                        "Loan application not found: " + event.loanApplicationId(), HttpStatus.NOT_FOUND));

        // Idempotency check — if already in a terminal state, skip
        if (app.getStatus().isTerminal()) {
            log.warn("Loan {} is already in terminal state {}. Skipping duplicate decision.",
                    app.getTrackingNumber(), app.getStatus());
            return;
        }

        if (app.getStatus() != LoanStatus.UNDERWRITING) {
            log.warn("Loan {} is in unexpected state {} for underwriting decision. Applying anyway.",
                    app.getTrackingNumber(), app.getStatus());
        }

        LoanStatus previousStatus = app.getStatus();
        LoanStatus newStatus = LoanStatus.valueOf(event.decision());
        app.applyDecision(newStatus);
        app.setNotes(event.decisionReason());

        recordHistory(app.getId(), previousStatus, newStatus, null,
                "Underwriting decision: " + event.decision() + " — " + event.decisionReason());

        log.info("Applied underwriting decision for loan {}: {} → {}",
                app.getTrackingNumber(), previousStatus, newStatus);
    }

    // ---- Queries ----

    @Transactional(readOnly = true)
    public Page<LoanResponse> listAllApplications(LoanStatus statusFilter, Pageable pageable) {
        Page<LoanApplication> page;
        if (statusFilter != null) {
            page = loanRepo.findByStatus(statusFilter, pageable);
        } else {
            page = loanRepo.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> listBorrowerApplications(Long borrowerId, Pageable pageable) {
        return loanRepo.findByBorrowerId(borrowerId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public LoanResponse getApplication(Long loanId, JwtClaims caller) {
        LoanApplication app = findOrThrow(loanId);

        // Borrowers can only see their own applications
        if ("BORROWER".equals(caller.role()) && !caller.userId().equals(app.getBorrowerId())) {
            throw new BusinessException("You can only view your own applications", HttpStatus.FORBIDDEN);
        }

        return toResponse(app);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getStatusHistory(Long loanId) {
        findOrThrow(loanId); // verify the loan exists
        return historyRepo.findByLoanApplicationIdOrderByCreatedAtAsc(loanId).stream()
                .map(h -> new StatusHistoryResponse(
                        h.getPreviousStatus(),
                        h.getNewStatus(),
                        h.getChangedBy(),
                        h.getChangeReason(),
                        h.getCreatedAt()
                ))
                .toList();
    }

    // ---- Helpers ----

    private LoanApplication findOrThrow(Long loanId) {
        return loanRepo.findById(loanId)
                .orElseThrow(() -> new BusinessException("Loan application not found: " + loanId, HttpStatus.NOT_FOUND));
    }

    private void recordHistory(Long loanId, LoanStatus prev, LoanStatus next, Long changedBy, String reason) {
        historyRepo.save(new LoanStatusHistory(
                loanId,
                prev != null ? prev.name() : null,
                next.name(),
                changedBy,
                reason
        ));
    }

    private String generateTrackingNumber() {
        String datePrefix = "LF-" + LocalDate.now().format(DATE_FORMAT) + "-";
        long count = loanRepo.countByTrackingNumberStartingWith(datePrefix);
        return datePrefix + String.format("%04d", count + 1);
    }

    private LoanResponse toResponse(LoanApplication app) {
        return new LoanResponse(
                app.getId(),
                app.getTrackingNumber(),
                app.getBorrowerName(),
                app.getBorrowerEmail(),
                app.getLoanType().name(),
                app.getRequestedAmount(),
                app.getAnnualIncome(),
                app.getCreditScore(),
                app.getEmploymentStatus(),
                app.getStatus().name(),
                app.getAssignedOfficerId(),
                app.getNotes(),
                app.getCreatedAt(),
                app.getUpdatedAt()
        );
    }

    // ---- Internal Spring Events (trigger Kafka sends after commit) ----

    public record LoanSubmittedInternalEvent(LoanApplication application) {}
    public record LoanSentToUnderwritingInternalEvent(LoanApplication application) {}

    /**
     * Listens for internal Spring events and publishes to Kafka ONLY after the DB transaction commits.
     * This prevents orphaned Kafka messages if the transaction rolls back.
     */
    @Component
    public static class KafkaAfterCommitPublisher {

        private final LoanEventProducer kafkaProducer;

        public KafkaAfterCommitPublisher(LoanEventProducer kafkaProducer) {
            this.kafkaProducer = kafkaProducer;
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        public void onLoanSubmitted(LoanSubmittedInternalEvent event) {
            kafkaProducer.sendLoanSubmittedEvent(event.application());
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        public void onSentToUnderwriting(LoanSentToUnderwritingInternalEvent event) {
            kafkaProducer.sendToUnderwritingEvent(event.application());
        }
    }
}
