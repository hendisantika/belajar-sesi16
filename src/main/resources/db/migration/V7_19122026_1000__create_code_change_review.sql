-- =====================================================================
-- HITL code review: AI memberi saran, MANUSIA mengklasifikasi (VALID / BERISIKO / HALUSINASI) & memutuskan.
-- Approval gate: merge hanya boleh setelah semua saran diklasifikasi, test & security check hijau,
-- dan di-approve reviewer manusia yang BUKAN pengusul perubahan.
-- =====================================================================
CREATE TABLE code_change_review
(
    id                 BIGSERIAL PRIMARY KEY,
    company_id         BIGINT       NOT NULL REFERENCES company (id),
    title              VARCHAR(200) NOT NULL,
    -- diff disimpan SETELAH redaksi secret
    diff_redacted      TEXT         NOT NULL,
    ai_assisted_parts  VARCHAR(500),
    requested_by       VARCHAR(60)  NOT NULL,
    ai_model           VARCHAR(80),
    ai_review          TEXT,
    status             VARCHAR(20)  NOT NULL DEFAULT 'AI_REVIEWED',
    tests_passed       BOOLEAN,
    security_passed    BOOLEAN,
    evidence_note      TEXT,
    decided_by         VARCHAR(60),
    decided_at         TIMESTAMPTZ,
    decision_note      VARCHAR(500),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_review_status CHECK (status IN ('AI_REVIEWED', 'APPROVED', 'REJECTED'))
);

CREATE TABLE ai_suggestion
(
    id             BIGSERIAL PRIMARY KEY,
    review_id      BIGINT       NOT NULL REFERENCES code_change_review (id) ON DELETE CASCADE,
    seq            INT          NOT NULL,
    suggestion     TEXT         NOT NULL,
    -- petunjuk heuristik otomatis (BUKAN keputusan): mis. method tidak ada di diff -> kemungkinan halusinasi
    hint_category  VARCHAR(20),
    hint_reason    VARCHAR(300),
    -- keputusan manusia
    category       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reason         VARCHAR(500),
    decision       VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    classified_by  VARCHAR(60),
    classified_at  TIMESTAMPTZ,
    CONSTRAINT chk_suggestion_category CHECK (category IN ('PENDING', 'VALID', 'BERISIKO', 'HALUSINASI')),
    CONSTRAINT chk_suggestion_hint CHECK (hint_category IS NULL OR hint_category IN ('VALID', 'BERISIKO', 'HALUSINASI')),
    CONSTRAINT chk_suggestion_decision CHECK (decision IN ('PENDING', 'TERIMA', 'TOLAK', 'UBAH'))
);

CREATE INDEX idx_review_company ON code_change_review (company_id, created_at DESC);
CREATE INDEX idx_suggestion_review ON ai_suggestion (review_id);
