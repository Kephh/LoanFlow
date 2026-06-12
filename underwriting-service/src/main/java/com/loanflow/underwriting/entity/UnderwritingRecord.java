package com.loanflow.underwriting.entity;

import com.loanflow.underwriting.enums.Decision;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "underwriting_records")
public class UnderwritingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_application_id", nullable = false)
    private Long loanApplicationId;

    @Column(name = "tracking_number", nullable = false, length = 20)
    private String trackingNumber;

    @Column(name = "borrower_name", nullable = false, length = 255)
    private String borrowerName;

    @Column(name = "requested_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "annual_income", nullable = false, precision = 15, scale = 2)
    private BigDecimal annualIncome;

    @Column(name = "credit_score", nullable = false)
    private int creditScore;

    @Column(name = "dti_ratio", precision = 5, scale = 2)
    private BigDecimal dtiRatio;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Decision decision;

    @Column(name = "decision_reason", nullable = false, columnDefinition = "TEXT")
    private String decisionReason;

    @Column(name = "evaluated_by", nullable = false, length = 100)
    private String evaluatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected UnderwritingRecord() {}

    public UnderwritingRecord(Long loanApplicationId, String trackingNumber, String borrowerName,
                               BigDecimal requestedAmount, BigDecimal annualIncome, int creditScore,
                               BigDecimal dtiRatio, BigDecimal riskScore, Decision decision,
                               String decisionReason, String evaluatedBy) {
        this.loanApplicationId = loanApplicationId;
        this.trackingNumber = trackingNumber;
        this.borrowerName = borrowerName;
        this.requestedAmount = requestedAmount;
        this.annualIncome = annualIncome;
        this.creditScore = creditScore;
        this.dtiRatio = dtiRatio;
        this.riskScore = riskScore;
        this.decision = decision;
        this.decisionReason = decisionReason;
        this.evaluatedBy = evaluatedBy;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getLoanApplicationId() { return loanApplicationId; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getBorrowerName() { return borrowerName; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public BigDecimal getAnnualIncome() { return annualIncome; }
    public int getCreditScore() { return creditScore; }
    public BigDecimal getDtiRatio() { return dtiRatio; }
    public BigDecimal getRiskScore() { return riskScore; }
    public Decision getDecision() { return decision; }
    public String getDecisionReason() { return decisionReason; }
    public String getEvaluatedBy() { return evaluatedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
