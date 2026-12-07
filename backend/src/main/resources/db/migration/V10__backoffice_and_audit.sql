-- =====================================================================
-- KALOS BACKEND - V10__backoffice_and_audit.sql
-- Phase F : back-office (comptes admin, RBAC, refresh tokens, audit immuable, historique de configuration)
-- =====================================================================

CREATE TABLE admin_users (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                 BIGINT       NOT NULL DEFAULT 0,

    full_name               VARCHAR(120) NOT NULL,
    email                   VARCHAR(180) NOT NULL,
    password_hash           VARCHAR(100) NOT NULL,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',

    totp_secret_encrypted   TEXT,
    totp_enrolled           BOOLEAN      NOT NULL DEFAULT FALSE,
    last_totp_step          BIGINT,

    failed_login_attempts   INTEGER      NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0),
    locked_until            TIMESTAMPTZ,
    last_login_at           TIMESTAMPTZ,
    last_login_ip           VARCHAR(45),
    password_changed_at     TIMESTAMPTZ,

    CONSTRAINT ck_admin_user_status CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    CONSTRAINT ck_admin_user_totp CHECK (totp_enrolled = FALSE OR totp_secret_encrypted IS NOT NULL)
);

-- Unicité de l'e-mail sans tenir compte de la casse.
CREATE UNIQUE INDEX uq_admin_user_email ON admin_users (lower(email));

CREATE TABLE admin_roles (
    admin_user_id   UUID        NOT NULL,
    role            VARCHAR(30) NOT NULL,

    PRIMARY KEY (admin_user_id, role),
    CONSTRAINT fk_admin_role_user FOREIGN KEY (admin_user_id) REFERENCES admin_users (id) ON DELETE CASCADE,
    CONSTRAINT ck_admin_role CHECK (role IN ('SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY'))
);

-- Refresh tokens : seul le hash SHA-256 est stocké. "family_id" regroupe les rotations successives d'une même session.
CREATE TABLE admin_refresh_tokens (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

    admin_user_id     UUID        NOT NULL,
    token_hash        CHAR(64)    NOT NULL,
    family_id         UUID        NOT NULL,
    expires_at        TIMESTAMPTZ NOT NULL,
    revoked_at        TIMESTAMPTZ,
    replaced_by_id    UUID,
    ip_address        VARCHAR(45),
    user_agent        VARCHAR(255),

    CONSTRAINT fk_refresh_token_user FOREIGN KEY (admin_user_id) REFERENCES admin_users (id) ON DELETE CASCADE,
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_token_user ON admin_refresh_tokens (admin_user_id);
CREATE INDEX idx_refresh_token_family ON admin_refresh_tokens (family_id);
CREATE INDEX idx_refresh_token_expires ON admin_refresh_tokens (expires_at);

-- Journal d'audit IMMUABLE (aucune clé étrangère : la trace survit à tout, y compris à la suppression d'un compte).
CREATE TABLE admin_audit_logs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id            UUID,
    admin_email         VARCHAR(180),
    action_type         VARCHAR(40)  NOT NULL,
    outcome             VARCHAR(10)  NOT NULL,
    target_entity       VARCHAR(40),
    target_entity_id    VARCHAR(100),
    old_value_json      TEXT,
    new_value_json      TEXT,
    reason              VARCHAR(500),
    ip_address          VARCHAR(45),
    user_agent          VARCHAR(255),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_audit_outcome CHECK (outcome IN ('SUCCESS', 'DENIED', 'FAILURE'))
);
CREATE INDEX idx_audit_created_at ON admin_audit_logs (created_at DESC);
CREATE INDEX idx_audit_admin ON admin_audit_logs (admin_id, created_at DESC);
CREATE INDEX idx_audit_target ON admin_audit_logs (target_entity, target_entity_id);
CREATE INDEX idx_audit_action ON admin_audit_logs (action_type, created_at DESC);

-- Historique des changements de configuration (immuable également).
CREATE TABLE system_config_changes (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    config_key      VARCHAR(100) NOT NULL,
    old_value       TEXT,
    new_value       TEXT         NOT NULL,
    admin_id        UUID         NOT NULL,
    reason          VARCHAR(500) NOT NULL,
    changed_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_config_change_key ON system_config_changes (config_key, changed_at DESC);

-- Immuabilité imposée par la base, indépendamment de l'application.
CREATE FUNCTION forbid_immutable_table_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'La table % est immuable : % interdit', TG_TABLE_NAME, TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_admin_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON admin_audit_logs
    FOR EACH ROW EXECUTE FUNCTION forbid_immutable_table_mutation();

CREATE TRIGGER trg_system_config_changes_immutable
    BEFORE UPDATE OR DELETE ON system_config_changes
    FOR EACH ROW EXECUTE FUNCTION forbid_immutable_table_mutation();

-- Suivi des remboursements exécutés (créance REFUND_PAYABLE liquidée manuellement par un admin).
ALTER TABLE transactions ADD COLUMN refund_executed_at       TIMESTAMPTZ;
ALTER TABLE transactions ADD COLUMN refund_proof_reference   VARCHAR(100);
ALTER TABLE transactions ADD COLUMN refund_executed_by       UUID;
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_refund_executed CHECK (
    (refund_executed_at IS NULL AND refund_proof_reference IS NULL AND refund_executed_by IS NULL)
    OR
    (refund_executed_at IS NOT NULL AND refund_proof_reference IS NOT NULL AND refund_executed_by IS NOT NULL)
);

-- Index de recherche du back-office.
CREATE INDEX idx_transaction_created_at ON transactions (created_at DESC);
CREATE INDEX idx_transaction_direction_status_created ON transactions (direction, status, created_at DESC);
-- Remboursements à traiter (REFUNDED sans exécution enregistrée).
CREATE INDEX idx_transaction_refund_pending ON transactions (updated_at)
    WHERE status = 'REFUNDED' AND refund_executed_at IS NULL;
-- Transactions en cours de traitement (candidates à MANUAL_REVIEW).
CREATE INDEX idx_transaction_in_progress ON transactions (updated_at)
    WHERE status IN ('PAYMENT_PROCESSING', 'CRYPTO_PAYOUT_PROCESSING');