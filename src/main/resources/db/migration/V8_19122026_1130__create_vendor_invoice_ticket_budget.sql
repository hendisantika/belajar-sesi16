-- =====================================================================
-- Use case Spring AI:
--  UC1 vendor + invoice_intake (file asli & hasil ekstraksi disimpan untuk audit)
--  UC3 service_ticket (simulasi integrasi Jira Service Management, Sesi 15)
--  UC4 budget + variance_narrative (angka dari SQL, narasi AI = draft yang direview controller)
-- =====================================================================
CREATE TABLE vendor
(
    id         BIGSERIAL PRIMARY KEY,
    company_id BIGINT       NOT NULL REFERENCES company (id),
    name       VARCHAR(150) NOT NULL,
    npwp       VARCHAR(25)  NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_vendor_npwp UNIQUE (company_id, npwp)
);

CREATE TABLE invoice_intake
(
    id              BIGSERIAL PRIMARY KEY,
    company_id      BIGINT       NOT NULL REFERENCES company (id),
    vendor_npwp     VARCHAR(25),
    invoice_number  VARCHAR(60),
    journal_id      BIGINT REFERENCES journal (id),
    file_name       VARCHAR(255) NOT NULL,
    content_type    VARCHAR(50)  NOT NULL,
    file_sha256     CHAR(64)     NOT NULL,
    original_file   BYTEA        NOT NULL,
    extracted_json  TEXT         NOT NULL,
    issues          TEXT,
    model           VARCHAR(80),
    created_by      VARCHAR(60)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_invoice_dup ON invoice_intake (company_id, vendor_npwp, invoice_number);
CREATE INDEX idx_invoice_sha ON invoice_intake (company_id, file_sha256);

CREATE TABLE service_ticket
(
    id            BIGSERIAL PRIMARY KEY,
    company_id    BIGINT       NOT NULL REFERENCES company (id),
    ticket_key    VARCHAR(20)  NOT NULL UNIQUE,
    sender        VARCHAR(150) NOT NULL,
    subject       VARCHAR(255) NOT NULL,
    body_redacted TEXT         NOT NULL,
    request_type  VARCHAR(30)  NOT NULL,
    priority      VARCHAR(5),
    ai_category   VARCHAR(30),
    ai_priority   VARCHAR(5),
    ai_summary    VARCHAR(500),
    ai_confidence NUMERIC(4, 3),
    created_by    VARCHAR(60)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE budget
(
    id         BIGSERIAL PRIMARY KEY,
    company_id BIGINT         NOT NULL REFERENCES company (id),
    period     VARCHAR(7)     NOT NULL,
    account_id BIGINT         NOT NULL REFERENCES account (id),
    amount     NUMERIC(19, 2) NOT NULL,
    CONSTRAINT uq_budget UNIQUE (company_id, period, account_id)
);

CREATE TABLE variance_narrative
(
    id                 BIGSERIAL PRIMARY KEY,
    company_id         BIGINT       NOT NULL REFERENCES company (id),
    period             VARCHAR(7)   NOT NULL,
    data_json          TEXT         NOT NULL,
    draft_text         TEXT         NOT NULL,
    unverified_numbers VARCHAR(500),
    final_text         TEXT,
    status             VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
    model              VARCHAR(80),
    created_by         VARCHAR(60)  NOT NULL,
    approved_by        VARCHAR(60),
    approved_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_narrative_status CHECK (status IN ('DRAFT', 'APPROVED'))
);
