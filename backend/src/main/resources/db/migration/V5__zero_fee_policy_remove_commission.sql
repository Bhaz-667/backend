-- =====================================================================
-- KALOS BACKEND - V4__zero_fee_policy_remove_commission.sql
-- Politique "0 frais" : KALOS agit en pont de conversion pur, sans commission
-- de service. Le montant net versé au bénéficiaire est désormais strictement
-- égal au montant FCFA saisi par l'expéditeur.
-- =====================================================================

-- Sécurité : purge d'éventuelles écritures COMMISSION_REVENUE déjà enregistrées,
-- avant de resserrer la contrainte CHECK ci-dessous (sinon ALTER TABLE échouerait
-- si des lignes existantes violent la nouvelle contrainte).
DELETE FROM transaction_ledgers WHERE account_code = 'COMMISSION_REVENUE';

ALTER TABLE transaction_ledgers DROP CONSTRAINT ck_ledger_account_code;
ALTER TABLE transaction_ledgers ADD CONSTRAINT ck_ledger_account_code
    CHECK (account_code IN ('USDT_HOLDING', 'FCFA_PAYOUT', 'NETWORK_FEE_EXPENSE', 'REFUND_PAYABLE'));

-- La colonne commission_fcfa n'a plus lieu d'être : KALOS ne prélève aucun frais.
ALTER TABLE transactions DROP COLUMN commission_fcfa;

-- Le paramètre de taux de commission n'a plus de sens dans ce modèle économique.
DELETE FROM system_configs WHERE config_key = 'COMMISSION_RATE_PERCENT';