CREATE TABLE loan_applications (
    id                  BIGSERIAL PRIMARY KEY,
    tracking_number     VARCHAR(20)    NOT NULL UNIQUE,
    borrower_id         BIGINT         NOT NULL,
    borrower_email      VARCHAR(255)   NOT NULL,
    borrower_name       VARCHAR(255)   NOT NULL,
    loan_type           VARCHAR(50)    NOT NULL CHECK (loan_type IN ('PERSONAL', 'MORTGAGE', 'AUTO', 'BUSINESS')),
    requested_amount    NUMERIC(15,2)  NOT NULL,
    annual_income       NUMERIC(15,2)  NOT NULL,
    credit_score        INT            NOT NULL,
    employment_status   VARCHAR(50)    NOT NULL,
    status              VARCHAR(30)    NOT NULL DEFAULT 'SUBMITTED'
                        CHECK (status IN ('SUBMITTED', 'IN_REVIEW', 'UNDERWRITING', 'APPROVED', 'DENIED', 'REFERRED')),
    assigned_officer_id BIGINT,
    notes               TEXT,
    created_at          TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_loan_app_status ON loan_applications(status);
CREATE INDEX idx_loan_app_borrower ON loan_applications(borrower_id);
CREATE INDEX idx_loan_app_tracking ON loan_applications(tracking_number);
