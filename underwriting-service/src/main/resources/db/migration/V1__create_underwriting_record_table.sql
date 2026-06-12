CREATE TABLE underwriting_records (
    id                  BIGSERIAL PRIMARY KEY,
    loan_application_id BIGINT         NOT NULL,
    tracking_number     VARCHAR(20)    NOT NULL,
    borrower_name       VARCHAR(255)   NOT NULL,
    requested_amount    NUMERIC(15,2)  NOT NULL,
    annual_income       NUMERIC(15,2)  NOT NULL,
    credit_score        INT            NOT NULL,
    dti_ratio           NUMERIC(5,2),
    risk_score          NUMERIC(5,2),
    decision            VARCHAR(20)    NOT NULL CHECK (decision IN ('APPROVED', 'DENIED', 'REFERRED')),
    decision_reason     TEXT           NOT NULL,
    evaluated_by        VARCHAR(100)   NOT NULL DEFAULT 'SYSTEM',
    created_at          TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_uw_loan ON underwriting_records(loan_application_id);
CREATE UNIQUE INDEX idx_uw_loan_unique ON underwriting_records(loan_application_id);
