-- =====================================================================
-- Ledger capstone: COA -> Journal -> Posting -> GL -> Trial Balance
-- =====================================================================
CREATE TABLE account
(
    id         BIGSERIAL PRIMARY KEY,
    company_id BIGINT       NOT NULL REFERENCES company (id),
    code       VARCHAR(4)   NOT NULL,
    name       VARCHAR(120) NOT NULL,
    type       VARCHAR(20)  NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_account_code UNIQUE (company_id, code),
    CONSTRAINT chk_account_code CHECK (code ~ '^[0-9]{4}$'),
    CONSTRAINT chk_account_type CHECK (type IN ('ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'))
);

CREATE TABLE accounting_period
(
    id         BIGSERIAL PRIMARY KEY,
    company_id BIGINT      NOT NULL REFERENCES company (id),
    period     VARCHAR(7)  NOT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    locked_by  VARCHAR(60),
    locked_at  TIMESTAMPTZ,
    CONSTRAINT uq_period UNIQUE (company_id, period),
    CONSTRAINT chk_period_status CHECK (status IN ('OPEN', 'LOCKED'))
);

CREATE TABLE journal
(
    id              BIGSERIAL PRIMARY KEY,
    company_id      BIGINT       NOT NULL REFERENCES company (id),
    journal_no      VARCHAR(30)  NOT NULL,
    entry_date      DATE         NOT NULL,
    description     VARCHAR(255) NOT NULL,
    status          VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
    -- asal jurnal: MANUAL atau AI_INVOICE (draft hasil ekstraksi faktur, wajib review manusia)
    source          VARCHAR(20)  NOT NULL DEFAULT 'MANUAL',
    -- temuan validasi deterministik untuk draft dari AI (mis. "Vendor tidak terdaftar")
    review_issues   TEXT,
    created_by      VARCHAR(60)  NOT NULL,
    approved_by     VARCHAR(60),
    approved_at     TIMESTAMPTZ,
    posted_by       VARCHAR(60),
    posted_at       TIMESTAMPTZ,
    idempotency_key VARCHAR(80),
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_journal_no UNIQUE (company_id, journal_no),
    CONSTRAINT uq_journal_idempotency UNIQUE (company_id, idempotency_key),
    CONSTRAINT chk_journal_status CHECK (status IN ('DRAFT', 'APPROVED', 'POSTED')),
    CONSTRAINT chk_journal_source CHECK (source IN ('MANUAL', 'AI_INVOICE'))
);

CREATE TABLE journal_line
(
    id          BIGSERIAL PRIMARY KEY,
    journal_id  BIGINT         NOT NULL REFERENCES journal (id) ON DELETE CASCADE,
    line_no     INT            NOT NULL,
    account_id  BIGINT         NOT NULL REFERENCES account (id),
    description VARCHAR(255),
    -- uang selalu NUMERIC/BigDecimal, tidak pernah double (presisi)
    debit       NUMERIC(19, 2) NOT NULL DEFAULT 0,
    credit      NUMERIC(19, 2) NOT NULL DEFAULT 0,
    CONSTRAINT chk_line_amount CHECK (debit >= 0 AND credit >= 0 AND (debit = 0 OR credit = 0))
);

CREATE INDEX idx_journal_company_status ON journal (company_id, status, entry_date);
CREATE INDEX idx_journal_line_journal ON journal_line (journal_id);
CREATE INDEX idx_journal_line_account ON journal_line (account_id);
