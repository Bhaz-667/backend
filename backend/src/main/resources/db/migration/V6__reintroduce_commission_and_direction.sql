-- =====================================================================
-- KALOS BACKEND - V6__reintroduce_commission_and_direction.sql
-- Abrogation de la politique "0 frais" (V5) : réintroduction d'une
-- commission KALOS de 1%, bidirectionnelle. Introduction du champ
-- 'direction' qui prépare le Flux 2 (Mobile Money -> Crypto, Phase E) :
-- toute transaction existante est rétroactivement qualifiée en
-- CRYPTO_TO_MOBILE_MONEY, seul sens supporté jusqu'ici.
-- =====================================================================

ALTER TABLE transactions ADD COLUMN direction VARCHAR(30);
UPDATE transactions SET direction = 'CRYPTO_TO_MOBILE_MONEY' WHERE direction IS NULL;
ALTER TABLE transactions ALTER COLUMN direction SET NOT NULL;
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_direction
    CHECK (direction IN ('CRYPTO_TO_MOBILE_MONEY', 'MOBILE_MONEY_TO_CRYPTO'));

CREATE INDEX idx_transaction_direction ON transactions (direction);

ALTER TABLE transactions ADD COLUMN commission_fcfa NUMERIC(15,2) CHECK (commission_fcfa >= 0);
ALTER TABLE transactions ADD COLUMN commission_usdt NUMERIC(19,6) CHECK (commission_usdt >= 0);

ALTER TABLE transaction_ledgers DROP CONSTRAINT ck_ledger_account_code;
ALTER TABLE transaction_ledgers ADD CONSTRAINT ck_ledger_account_code
    CHECK (account_code IN ('USDT_HOLDING', 'FCFA_PAYOUT', 'NETWORK_FEE_EXPENSE', 'REFUND_PAYABLE', 'COMMISSION_REVENUE'));

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('COMMISSION_RATE_PERCENT', '1', 'DECIMAL',
     'Taux de commission KALOS appliqué sur chaque transaction, dans les deux sens (Crypto->Mobile Money et Mobile Money->Crypto).',
     TRUE);