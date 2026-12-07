-- =====================================================================
-- KALOS BACKEND - V7__frankfurter_rates.sql
-- Phase C : taux de change alimenté par Frankfurter.
--  - rate_date : date de publication du taux (sert à la règle de fraîcheur)
--  - exchange_rate_fetch_logs : journal de chaque tentative de synchronisation
--  - EXCHANGE_RATE_MAX_AGE_DAYS : âge maximal d'un taux pour émettre un devis
-- =====================================================================

ALTER TABLE exchange_rates ADD COLUMN rate_date DATE;

-- Les lignes existantes (dont le taux manuel 610 inséré en V1) sont rattachées à leur date d'entrée en vigueur.
UPDATE exchange_rates SET rate_date = (effective_from AT TIME ZONE 'UTC')::date WHERE rate_date IS NULL;

ALTER TABLE exchange_rates ALTER COLUMN rate_date SET NOT NULL;

CREATE TABLE exchange_rate_fetch_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    provider        VARCHAR(30)   NOT NULL,
    base_currency   VARCHAR(10)   NOT NULL,
    quote_currency  VARCHAR(10)   NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    fetched_rate    NUMERIC(19,6),
    rate_date       DATE,
    error_message   VARCHAR(1000),
    duration_ms     BIGINT,
    attempted_at    TIMESTAMPTZ   NOT NULL,

    CONSTRAINT ck_fetch_log_status CHECK (status IN ('SUCCESS', 'UNCHANGED', 'FAILURE'))
);

CREATE INDEX idx_fetch_log_attempted_at ON exchange_rate_fetch_logs (attempted_at);
CREATE INDEX idx_fetch_log_status_attempted_at ON exchange_rate_fetch_logs (status, attempted_at);

COMMENT ON TABLE exchange_rate_fetch_logs IS 'Journal des tentatives de synchronisation du taux de change (succès, inchangé, échec).';

INSERT INTO system_configs (config_key, config_value, value_type, description, is_editable) VALUES
    ('EXCHANGE_RATE_MAX_AGE_DAYS', '5', 'INTEGER',
     'Âge maximal (jours) du taux de change actif au-delà duquel les nouveaux devis et initiations sont refusés.', TRUE);