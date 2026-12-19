-- =====================================================================
-- Audit log setiap panggilan AI (OWASP LLM02/LLM09, ISO 27001 A.8.15 logging).
-- Prompt & respons disimpan SETELAH redaksi dan dipotong; tidak ada secret / NPWP mentah di tabel ini.
-- =====================================================================
CREATE TABLE ai_audit_log
(
    id               BIGSERIAL PRIMARY KEY,
    company_id       BIGINT       NOT NULL REFERENCES company (id),
    username         VARCHAR(60)  NOT NULL,
    feature          VARCHAR(40)  NOT NULL,
    model            VARCHAR(80),
    prompt_redacted  TEXT,
    response_redacted TEXT,
    redaction_count  INT          NOT NULL DEFAULT 0,
    flags            VARCHAR(500),
    outcome          VARCHAR(20)  NOT NULL,
    latency_ms       BIGINT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_ai_outcome CHECK (outcome IN ('SUCCESS', 'BLOCKED', 'FLAGGED', 'ERROR'))
);

CREATE INDEX idx_ai_audit_company_created ON ai_audit_log (company_id, created_at DESC);
