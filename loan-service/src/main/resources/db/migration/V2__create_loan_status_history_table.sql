CREATE TABLE loan_status_history (
    id                  BIGSERIAL PRIMARY KEY,
    loan_application_id BIGINT       NOT NULL REFERENCES loan_applications(id),
    previous_status     VARCHAR(30),
    new_status          VARCHAR(30)  NOT NULL,
    changed_by          BIGINT,
    change_reason       TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_status_history_loan ON loan_status_history(loan_application_id);
