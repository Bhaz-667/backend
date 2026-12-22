-- =====================================================================
-- KALOS BACKEND - V11__update_mobile_money_operators.sql
-- Synchronise la contrainte ck_transaction_mm_operator avec l'enum Java
-- MobileMoneyOperator (rebranding TMONEY -> MIXX_BY_YAS, MOOV_MONEY -> MOOV_AFRICA).
-- =====================================================================

ALTER TABLE transactions
    DROP CONSTRAINT IF EXISTS ck_transaction_mm_operator;

-- Migre d'éventuelles lignes historiques pour éviter une erreur de lecture
-- côté Hibernate (@Enumerated(EnumType.STRING)) après le renommage de l'enum.
UPDATE transactions
SET mobile_money_operator = 'MIXX_BY_YAS'
WHERE mobile_money_operator = 'TMONEY';

UPDATE transactions
SET mobile_money_operator = 'MOOV_AFRICA'
WHERE mobile_money_operator = 'MOOV_MONEY';

ALTER TABLE transactions
    ADD CONSTRAINT ck_transaction_mm_operator CHECK (
        mobile_money_operator IN (
            'MIXX_BY_YAS',
            'MOOV_AFRICA',
            'MTN_MOMO',
            'ORANGE_MONEY',
            'WAVE'
        )
    );