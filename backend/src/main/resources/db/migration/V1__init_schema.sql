-- =====================================================================
-- KALOS BACKEND - V1__init_schema.sql
-- Création du schéma initial : réseaux crypto, taux de change, config
-- système, anti-fraude, transactions, webhooks, idempotence, grand livre.
-- =====================================================================

-- Nécessaire pour gen_random_uuid() ; filet de sécurité si une insertion
-- SQL brute (hors application) doit générer un UUID.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- =====================================================================
-- TABLE : crypto_networks
-- =====================================================================
CREATE TABLE crypto_networks (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now(),

    network_code             VARCHAR(20)   NOT NULL,
    display_name             VARCHAR(60)   NOT NULL,
    chain_id                 VARCHAR(20),
    contract_address         VARCHAR(100)  NOT NULL,
    confirmations_required   INTEGER       NOT NULL CHECK (confirmations_required >= 0),
    estimated_network_fee    NUMERIC(19,6) NOT NULL CHECK (estimated_network_fee >= 0),
    min_deposit_usdt         NUMERIC(19,6) NOT NULL CHECK (min_deposit_usdt >= 0),
    max_deposit_usdt         NUMERIC(19,6) NOT NULL CHECK (max_deposit_usdt >= min_deposit_usdt),
    explorer_url_template    VARCHAR(255),
    is_active                BOOLEAN       NOT NULL DEFAULT TRUE,

    CONSTRAINT uk_crypto_network_code UNIQUE (network_code),
    CONSTRAINT ck_crypto_network_code CHECK (network_code IN ('USDT_TRC20', 'USDT_BEP20'))
);

COMMENT ON TABLE crypto_networks IS 'Configuration dynamique des réseaux blockchain supportés pour le dépôt USDT.';

-- =====================================================================
-- TABLE : exchange_rates
-- =====================================================================
CREATE TABLE exchange_rates (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

    base_currency     VARCHAR(10)   NOT NULL,
    quote_currency    VARCHAR(10)   NOT NULL,
    rate              NUMERIC(19,6) NOT NULL CHECK (rate > 0),
    source            VARCHAR(50)   NOT NULL,
    spread_margin     NUMERIC(6,4),
    effective_from    TIMESTAMPTZ   NOT NULL,
    effective_to      TIMESTAMPTZ,
    is_active         BOOLEAN       NOT NULL DEFAULT TRUE,

    CONSTRAINT ck_exchange_rate_period CHECK (effective_to IS NULL OR effective_to > effective_from)
);

CREATE INDEX idx_exchange_rate_pair_active ON exchange_rates (base_currency, quote_currency, is_active);
CREATE INDEX idx_exchange_rate_effective_from ON exchange_rates (effective_from);

-- Garantit qu'un seul taux "actif" existe par paire de devises à tout instant.
CREATE UNIQUE INDEX uk_exchange_rate_one_active_per_pair
    ON exchange_rates (base_currency, quote_currency)
    WHERE is_active = TRUE;

COMMENT ON TABLE exchange_rates IS 'Historique des taux de change appliqués (ex: 1 USDT = 610 XOF).';

-- =====================================================================
-- TABLE : system_configs
-- =====================================================================
CREATE TABLE system_configs (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    config_key     VARCHAR(100)  NOT NULL,
    config_value   TEXT          NOT NULL,
    value_type     VARCHAR(20)   NOT NULL,
    description    VARCHAR(500),
    is_editable    BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_by     VARCHAR(100),

    CONSTRAINT uk_system_config_key UNIQUE (config_key),
    CONSTRAINT ck_system_config_value_type CHECK (value_type IN ('STRING', 'INTEGER', 'DECIMAL', 'BOOLEAN', 'JSON'))
);

COMMENT ON TABLE system_configs IS 'Paramètres dynamiques globaux (bornes de montants, délais, taux de commission...).';

-- =====================================================================
-- TABLE : blacklisted_addresses
-- =====================================================================
CREATE TABLE blacklisted_addresses (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    entity_type   VARCHAR(20)   NOT NULL,
    value         VARCHAR(100)  NOT NULL,
    reason        VARCHAR(500)  NOT NULL,
    severity      VARCHAR(20)   NOT NULL,
    added_by      VARCHAR(100),
    is_active     BOOLEAN       NOT NULL DEFAULT TRUE,
    expires_at    TIMESTAMPTZ,

    CONSTRAINT uk_blacklist_type_value UNIQUE (entity_type, value),
    CONSTRAINT ck_blacklist_entity_type CHECK (entity_type IN ('WALLET_ADDRESS', 'PHONE_NUMBER', 'IP_ADDRESS')),
    CONSTRAINT ck_blacklist_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

CREATE INDEX idx_blacklist_value ON blacklisted_addresses (value);

COMMENT ON TABLE blacklisted_addresses IS 'Registre anti-fraude : adresses wallet, numéros ou IP bloqués.';

-- =====================================================================
-- TABLE : transactions (entité pivot)
-- =====================================================================
CREATE TABLE transactions (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT now(),

    reference                   VARCHAR(20)   NOT NULL,
    status                      VARCHAR(30)   NOT NULL DEFAULT 'PENDING',

    amount_fcfa                 NUMERIC(15,2) NOT NULL CHECK (amount_fcfa > 0),
    amount_usdt                 NUMERIC(19,6) NOT NULL CHECK (amount_usdt > 0),
    exchange_rate_applied       NUMERIC(19,6) NOT NULL CHECK (exchange_rate_applied > 0),
    commission_fcfa             NUMERIC(15,2) CHECK (commission_fcfa >= 0),
    net_payout_fcfa             NUMERIC(15,2) CHECK (net_payout_fcfa >= 0),

    crypto_network_id           UUID          NOT NULL,
    deposit_address             VARCHAR(100),
    on_chain_tx_hash            VARCHAR(100),
    current_confirmations       INTEGER       DEFAULT 0 CHECK (current_confirmations >= 0),
    required_confirmations      INTEGER,
    expires_at                  TIMESTAMPTZ,

    destination_phone_number    VARCHAR(20)   NOT NULL,
    mobile_money_operator       VARCHAR(20)   NOT NULL,
    payout_aggregator           VARCHAR(20),
    payout_provider_reference   VARCHAR(100),

    completed_at                TIMESTAMPTZ,
    failure_reason               VARCHAR(500),
    origin_ip_address            VARCHAR(45),
    user_agent                   VARCHAR(255),

    version                      BIGINT        NOT NULL DEFAULT 0,

    CONSTRAINT uk_transaction_reference UNIQUE (reference),
    CONSTRAINT fk_transaction_crypto_network
        FOREIGN KEY (crypto_network_id) REFERENCES crypto_networks (id)
        ON DELETE RESTRICT,
    CONSTRAINT ck_transaction_status CHECK (status IN (
        'PENDING', 'AWAITING_DEPOSIT', 'DEPOSIT_DETECTED', 'DEPOSIT_CONFIRMED',
        'PAYMENT_PROCESSING', 'COMPLETED', 'FAILED', 'EXPIRED', 'CANCELLED', 'REFUNDED'
    )),
    CONSTRAINT ck_transaction_mm_operator CHECK (mobile_money_operator IN (
        'TMONEY', 'MOOV_MONEY', 'MTN_MOMO', 'ORANGE_MONEY', 'WAVE'
    )),
    CONSTRAINT ck_transaction_payout_aggregator CHECK (
        payout_aggregator IS NULL OR payout_aggregator IN ('FEDAPAY', 'CINETPAY')
    )
);

CREATE INDEX idx_transaction_status ON transactions (status);
CREATE INDEX idx_transaction_deposit_address ON transactions (deposit_address);
CREATE INDEX idx_transaction_on_chain_tx_hash ON transactions (on_chain_tx_hash);
CREATE INDEX idx_transaction_expires_at ON transactions (expires_at);
CREATE INDEX idx_transaction_crypto_network_id ON transactions (crypto_network_id);
CREATE INDEX idx_transaction_destination_phone ON transactions (destination_phone_number);

COMMENT ON TABLE transactions IS 'Entité pivot : cycle de vie complet d''un transfert Crypto vers Mobile Money.';

-- =====================================================================
-- TABLE : payment_webhook_logs
-- =====================================================================
CREATE TABLE payment_webhook_logs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

    source              VARCHAR(20)   NOT NULL,
    event_type          VARCHAR(100),
    transaction_id      UUID,
    raw_payload         TEXT          NOT NULL,
    http_headers        TEXT,
    origin_ip_address   VARCHAR(45),
    signature_valid     BOOLEAN,
    status              VARCHAR(30)   NOT NULL DEFAULT 'RECEIVED',
    processing_error    VARCHAR(1000),
    received_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    processed_at        TIMESTAMPTZ,

    CONSTRAINT fk_webhook_log_transaction
        FOREIGN KEY (transaction_id) REFERENCES transactions (id)
        ON DELETE SET NULL,
    CONSTRAINT ck_webhook_source CHECK (source IN ('TATUM', 'BITQUERY', 'FEDAPAY', 'CINETPAY', 'INTERNAL')),
    CONSTRAINT ck_webhook_status CHECK (status IN (
        'RECEIVED', 'SIGNATURE_INVALID', 'PROCESSED', 'IGNORED_DUPLICATE', 'PROCESSING_FAILED'
    ))
);

CREATE INDEX idx_webhook_log_source_status ON payment_webhook_logs (source, status);
CREATE INDEX idx_webhook_log_received_at ON payment_webhook_logs (received_at);
CREATE INDEX idx_webhook_log_transaction_id ON payment_webhook_logs (transaction_id);

COMMENT ON TABLE payment_webhook_logs IS 'Journal brut et immuable de toute interaction webhook entrante, à des fins d''audit.';

-- =====================================================================
-- TABLE : idempotency_keys
-- =====================================================================
CREATE TABLE idempotency_keys (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

    key_value               VARCHAR(100)  NOT NULL,
    request_hash            VARCHAR(64)   NOT NULL,
    status                  VARCHAR(20)   NOT NULL DEFAULT 'IN_PROGRESS',
    response_status_code    INTEGER,
    response_body           TEXT,
    transaction_id          UUID,
    expires_at              TIMESTAMPTZ   NOT NULL,

    CONSTRAINT uk_idempotency_key_value UNIQUE (key_value),
    CONSTRAINT fk_idempotency_key_transaction
        FOREIGN KEY (transaction_id) REFERENCES transactions (id)
        ON DELETE SET NULL,
    CONSTRAINT ck_idempotency_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'FAILED'))
);

-- Une même transaction ne peut être rattachée qu'à une seule clé d'idempotence.
CREATE UNIQUE INDEX uk_idempotency_transaction_id
    ON idempotency_keys (transaction_id)
    WHERE transaction_id IS NOT NULL;

CREATE INDEX idx_idempotency_expires_at ON idempotency_keys (expires_at);

COMMENT ON TABLE idempotency_keys IS 'Protection contre les doubles requêtes, essentielle en environnement account-less.';

-- =====================================================================
-- TABLE : transaction_ledgers
-- =====================================================================
CREATE TABLE transaction_ledgers (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

    transaction_id    UUID          NOT NULL,
    entry_type        VARCHAR(10)   NOT NULL,
    account_code      VARCHAR(30)   NOT NULL,
    amount            NUMERIC(19,6) NOT NULL CHECK (amount > 0),
    currency          VARCHAR(10)   NOT NULL,
    balance_after     NUMERIC(19,6),
    description       VARCHAR(255),

    CONSTRAINT fk_ledger_transaction
        FOREIGN KEY (transaction_id) REFERENCES transactions (id)
        ON DELETE CASCADE,
    CONSTRAINT ck_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_ledger_account_code CHECK (account_code IN (
        'USDT_HOLDING', 'FCFA_PAYOUT', 'COMMISSION_REVENUE', 'NETWORK_FEE_EXPENSE', 'REFUND_PAYABLE'
    ))
);

CREATE INDEX idx_ledger_transaction ON transaction_ledgers (transaction_id);
CREATE INDEX idx_ledger_account_code ON transaction_ledgers (account_code);

COMMENT ON TABLE transaction_ledgers IS 'Grand livre comptable interne : traçabilité de tout mouvement de fonds.';

-- =====================================================================
-- DONNÉES DE RÉFÉRENCE MINIMALES (réseaux crypto + config système de base)
-- =====================================================================
INSERT INTO crypto_networks (
    network_code, display_name, chain_id, contract_address,
    confirmations_required, estimated_network_fee, min_deposit_usdt, max_deposit_usdt,
    explorer_url_template, is_active
) VALUES
    ('USDT_TRC20', 'USDT (TRON - TRC20)', '195',
     'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t',
     20, 1.000000, 1.000000, 5000.000000,
     'https://tronscan.org/#/transaction/{txHash}', TRUE),
    ('USDT_BEP20', 'USDT (BNB Smart Chain - BEP20)', '56',
     '0x55d398326f99059fF775485246999027B3197955',
     15, 0.500000, 1.000000, 5000.000000,
     'https://bscscan.com/tx/{txHash}', TRUE);

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('TRANSACTION_MIN_AMOUNT_FCFA', '100', 'INTEGER', 'Montant minimum autorisé par transaction, en FCFA.', TRUE),
    ('TRANSACTION_MAX_AMOUNT_FCFA', '200000', 'INTEGER', 'Montant maximum autorisé par transaction, en FCFA.', TRUE),
    ('DEPOSIT_TIMEOUT_MINUTES', '30', 'INTEGER', 'Délai avant expiration automatique d''une transaction sans dépôt reçu.', TRUE),
    ('COMMISSION_RATE_PERCENT', '1.5', 'DECIMAL', 'Taux de commission KALOS appliqué sur chaque transaction.', TRUE),
    ('IDEMPOTENCY_KEY_TTL_HOURS', '24', 'INTEGER', 'Durée de vie d''une clé d''idempotence avant purge.', TRUE);

INSERT INTO exchange_rates (base_currency, quote_currency, rate, source, spread_margin, effective_from, is_active) VALUES
    ('USDT', 'XOF', 610.000000, 'MANUAL_ADMIN', 0.0000, now(), TRUE);