CREATE TABLE investment_opportunities (
    id VARCHAR(30) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    units_left INTEGER NOT NULL,
    expected_return_min NUMERIC(7, 2) NOT NULL,
    expected_return_max NUMERIC(7, 2) NOT NULL,
    risk VARCHAR(20) NOT NULL,
    lock_in_months INTEGER NOT NULL,
    exit_description TEXT NOT NULL,

    CONSTRAINT chk_unit_price
        CHECK (unit_price > 0),

    CONSTRAINT chk_units_left
        CHECK (units_left >= 0),

    CONSTRAINT chk_return_range
        CHECK (expected_return_min <= expected_return_max),

    CONSTRAINT chk_risk
        CHECK (risk IN ('Low', 'Medium', 'High')),

    CONSTRAINT chk_lock_in
        CHECK (lock_in_months >= 0)
);