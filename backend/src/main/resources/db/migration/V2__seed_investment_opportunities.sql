INSERT INTO investment_opportunities (
    id,
    name,
    unit_price,
    units_left,
    expected_return_min,
    expected_return_max,
    risk,
    lock_in_months,
    exit_description
)
VALUES
(
    'OPP-101',
    'Bengaluru Cold Storage Fund',
    25000.00,
    40,
    9.00,
    11.00,
    'Low',
    24,
    'Units can be sold back only after the lock-in, subject to buyer availability.'
),
(
    'OPP-102',
    'Vintage Whisky Cask Pool',
    50000.00,
    3,
    12.00,
    16.00,
    'Medium',
    60,
    'No early exit.'
),
(
    'OPP-103',
    'Indie Film Slate 2027',
    10000.00,
    500,
    0.00,
    30.00,
    'High',
    36,
    'Returns depend on box office. Capital can be lost.'
);