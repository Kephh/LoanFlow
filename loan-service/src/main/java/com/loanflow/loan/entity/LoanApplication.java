package com.loanflow.loan.entity;

import com.loanflow.loan.enums.LoanStatus;
import com.loanflow.loan.enums.LoanType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_number", nullable = false, unique = true, length = 20)
    private String trackingNumber;

    @Column(name = "borrower_id", nullable = false)
    private Long borrowerId;

    @Column(name = "borrower_email", nullable = false, length = 255)
    private String borrowerEmail;

    @Column(name = "borrower_name", nullable = false, length = 255)
    private String borrowerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "loan_type", nullable = false, length = 50)
    private LoanType loanType;

    @Column(name = "requested_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "annual_income", nullable = false, precision = 15, scale = 2)
    private BigDecimal annualIncome;

    @Column(name = "credit_score", nullable = false)
    private int creditScore;

    @Column(name = "employment_status", nullable = false, length = 50)
    private String employmentStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoanStatus status;

    @Column(name = "assigned_officer_id")
    private Long assignedOfficerId;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LoanApplication() {}

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = LoanStatus.SUBMITTED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // --- Builder-style setters for construction ---

    public static LoanApplication create(String trackingNumber, Long borrowerId, String borrowerEmail,
                                          String borrowerName, LoanType loanType, BigDecimal requestedAmount,
                                          BigDecimal annualIncome, int creditScore, String employmentStatus) {
        LoanApplication app = new LoanApplication();
        app.trackingNumber = trackingNumber;
        app.borrowerId = borrowerId;
        app.borrowerEmail = borrowerEmail;
        app.borrowerName = borrowerName;
        app.loanType = loanType;
        app.requestedAmount = requestedAmount;
        app.annualIncome = annualIncome;
        app.creditScore = creditScore;
        app.employmentStatus = employmentStatus;
        app.status = LoanStatus.SUBMITTED;
        return app;
    }

    // --- State transitions ---

    public void assignForReview(Long officerId) {
        this.assignedOfficerId = officerId;
        this.status = LoanStatus.IN_REVIEW;
    }

    public void sendToUnderwriting() {
        this.status = LoanStatus.UNDERWRITING;
    }

    public void applyDecision(LoanStatus decision) {
        this.status = decision;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    // --- Getters ---

    public Long getId() { return id; }
    public String getTrackingNumber() { return trackingNumber; }
    public Long getBorrowerId() { return borrowerId; }
    public String getBorrowerEmail() { return borrowerEmail; }
    public String getBorrowerName() { return borrowerName; }
    public LoanType getLoanType() { return loanType; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public BigDecimal getAnnualIncome() { return annualIncome; }
    public int getCreditScore() { return creditScore; }
    public String getEmploymentStatus() { return employmentStatus; }
    public LoanStatus getStatus() { return status; }
    public Long getAssignedOfficerId() { return assignedOfficerId; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
