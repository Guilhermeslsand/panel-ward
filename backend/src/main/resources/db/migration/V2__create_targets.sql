CRREATE TABLE panel_ward.targets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    indicator_type VARCHAR(50) NOT NULL,
    value NUMERIC(9,2),
    year INTEGER NOT NULL,
    create_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,
    CONSTRAINT ck_targets_indicator_type CHECK (indicator_type IN (
        'SACRAMENT', 'BAPTISM', 'PARTICIPATING_MEMBERS',
        'RETURNING_MEMBERS', 'RECOMMENDATIONS', 'FASTING'
    )),
    CONSTRAINT ck_targets_positive_value CHECK (value > 0 AND value <= 10000.99),
    CONSTRAINT ck_targets_year CHECK (year BETWEEN 2023 AND 2029),
    CONSTRAINT ck_targets_baptism_integer CHECK (
        indicator_type <> 'BAPTISM' OR value = trunc(value)
    )
);

CREATE UNIQUE INDEX uq_targets_active_indicator_year
    ON panel_ward.targets (indicator_type, year)
    WHERE deleted_at IS NULL;

CREATE INDEX ix_targets_active_year
    ON panel_ward.targets (year)
    WHERE deleted_at IS NULL;
