-- =====================================================================
-- Tenant (perusahaan) & pengguna. Setiap data finansial dan dokumen knowledge base memiliki company_id.
-- =====================================================================
CREATE TABLE company
(
    id         BIGSERIAL PRIMARY KEY,
    code       VARCHAR(20)  NOT NULL UNIQUE,
    name       VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE app_user
(
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(60)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    company_id      BIGINT       NOT NULL REFERENCES company (id),
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts INT          NOT NULL DEFAULT 0,
    locked_until    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_role
(
    user_id BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    role    VARCHAR(30) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT chk_user_role CHECK (role IN
                                    ('ACCOUNTANT', 'APPROVER', 'CONTROLLER', 'AUDITOR', 'ADMIN', 'DEVELOPER',
                                     'TECH_LEAD'))
);

CREATE INDEX idx_app_user_company ON app_user (company_id);
