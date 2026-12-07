-- =====================================================================
-- KALOS BACKEND - V9__flow2_mobile_money_to_crypto.sql
-- Phase E : Flux 2 (Mobile Money -> Crypto)
-- =====================================================================

-- Le numéro "destinataire" n'existe plus que pour le Flux 1.
ALTER TABLE transactions ALTER COLUMN destination_phone_number DROP NOT NULL;

ALTER TABLE transactions ADD COLUMN payer_phone_number          VARCHAR(20);
ALTER TABLE transactions ADD COLUMN reception_address           VARCHAR(100);
ALTER TABLE transactions ADD COLUMN net_payout_usdt             NUMERIC(19,6) CHECK (net_payout_usdt > 0);
ALTER TABLE transactions ADD COLUMN collect_token               VARCHAR(100);
ALTER TABLE transactions ADD COLUMN collect_requested_at        TIMESTAMPTZ;
-- Marqueur posé AVANT l'appel create_withdrawal (non idempotent) : empêche tout second envoi.
ALTER TABLE transactions ADD COLUMN crypto_payout_attempted_at  TIMESTAMPTZ;

-- Chaque flux a ses champs obligatoires.
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_direction_fields CHECK (
    (direction = 'CRYPTO_TO_MOBILE_MONEY' AND destination_phone_number IS NOT NULL)
    OR
    (direction = 'MOBILE_MONEY_TO_CRYPTO'
        AND payer_phone_number IS NOT NULL
        AND reception_address IS NOT NULL
        AND net_payout_usdt IS NOT NULL)
);

CREATE UNIQUE INDEX uq_transaction_collect_token
    ON transactions (collect_token) WHERE collect_token IS NOT NULL;
CREATE INDEX idx_transaction_payer_phone ON transactions (payer_phone_number);

-- Nouveaux statuts du Flux 2.
ALTER TABLE transactions DROP CONSTRAINT ck_transaction_status;
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_status CHECK (status IN (
    'PENDING',
    'AWAITING_DEPOSIT', 'DEPOSIT_DETECTED', 'DEPOSIT_CONFIRMED', 'PAYMENT_PROCESSING',
    'AWAITING_MOBILE_MONEY_PAYMENT', 'MOBILE_MONEY_PAYMENT_DETECTED',
    'MOBILE_MONEY_PAYMENT_CONFIRMED', 'CRYPTO_PAYOUT_PROCESSING',
    'COMPLETED', 'FAILED', 'EXPIRED', 'CANCELLED', 'REFUNDED'
));

-- Le payout du Flux 2 passe par CoinPayments.
ALTER TABLE transactions DROP CONSTRAINT ck_transaction_payout_aggregator;
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_payout_aggregator
    CHECK (payout_aggregator IS NULL OR payout_aggregator IN ('PAYDUNYA', 'COINPAYMENTS'));

-- Nouveau compte de grand livre : FCFA encaissés via Mobile Money.
ALTER TABLE transaction_ledgers DROP CONSTRAINT ck_ledger_account_code;
ALTER TABLE transaction_ledgers ADD CONSTRAINT ck_ledger_account_code CHECK (account_code IN (
    'USDT_HOLDING', 'FCFA_PAYOUT', 'COMMISSION_REVENUE', 'NETWORK_FEE_EXPENSE', 'REFUND_PAYABLE',
    'FCFA_COLLECTION'
));

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('MM_PAYMENT_TIMEOUT_MINUTES', '15', 'INTEGER',
     'Durée (minutes) laissée à l''utilisateur pour valider le paiement Mobile Money du Flux 2.', TRUE),
    ('MM_TO_CRYPTO_DEDUCT_NETWORK_FEE', 'true', 'BOOLEAN',
     'Si true, les frais réseau estimés sont déduits des USDT envoyés à l''utilisateur (Flux 2). Si false, KALOS les supporte.', TRUE);