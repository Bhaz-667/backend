-- =====================================================================
-- KALOS BACKEND - V2__update_external_providers.sql
-- Changement de fournisseurs externes : Tatum/Bitquery -> Coinpayments,
-- FedaPay/CinetPay -> PayDunya. Met à jour les contraintes CHECK en base
-- pour qu'elles restent le reflet exact des enums Java (défense en profondeur).
-- =====================================================================

ALTER TABLE payment_webhook_logs DROP CONSTRAINT ck_webhook_source;
ALTER TABLE payment_webhook_logs ADD CONSTRAINT ck_webhook_source
    CHECK (source IN ('COINPAYMENTS', 'PAYDUNYA', 'INTERNAL'));

ALTER TABLE transactions DROP CONSTRAINT ck_transaction_payout_aggregator;
ALTER TABLE transactions ADD CONSTRAINT ck_transaction_payout_aggregator
    CHECK (payout_aggregator IS NULL OR payout_aggregator IN ('PAYDUNYA'));