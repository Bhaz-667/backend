-- =====================================================================
-- KALOS BACKEND - V8__flow1_reliability.sql
-- Phase D : fiabilisation du Flux 1 (Crypto -> Mobile Money)
-- =====================================================================

ALTER TABLE transactions ADD COLUMN deposit_received_usdt NUMERIC(19,6);
ALTER TABLE transactions ADD COLUMN payout_requested_at   TIMESTAMPTZ;

-- Un même hash on-chain ne peut créditer qu'une seule transaction (anti-rejeu).
CREATE UNIQUE INDEX uq_transaction_on_chain_tx_hash
    ON transactions (on_chain_tx_hash) WHERE on_chain_tx_hash IS NOT NULL;

-- Un même jeton de versement ne peut appartenir qu'à une seule transaction.
CREATE UNIQUE INDEX uq_transaction_payout_provider_reference
    ON transactions (payout_provider_reference) WHERE payout_provider_reference IS NOT NULL;

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('DEPOSIT_UNDERPAYMENT_TOLERANCE_USDT', '0.01', 'DECIMAL',
     'Écart maximal (USDT) toléré entre le montant attendu et le montant reçu avant de traiter le dépôt comme insuffisant ou excédentaire.', TRUE);