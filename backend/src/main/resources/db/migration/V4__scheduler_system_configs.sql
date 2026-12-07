-- =====================================================================
-- KALOS BACKEND - V3__scheduler_system_configs.sql
-- Paramètres dynamiques nécessaires aux jobs de réconciliation (Étape 8),
-- et index de performance associé.
-- =====================================================================

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('PAYMENT_PROCESSING_RECONCILIATION_THRESHOLD_MINUTES', '15', 'INTEGER',
     'Délai d''inactivité (minutes) après lequel une transaction PAYMENT_PROCESSING est vérifiée auprès de PayDunya.', TRUE),
    ('PAYMENT_PROCESSING_HARD_FAILURE_THRESHOLD_MINUTES', '180', 'INTEGER',
     'Délai maximal (minutes) au-delà duquel un statut de versement indéterminé est traité comme un échec définitif nécessitant remboursement.', TRUE);

-- Le job de réconciliation filtre par (status, updated_at) : index dédié pour éviter un scan complet.
CREATE INDEX idx_transaction_status_updated_at ON transactions (status, updated_at);