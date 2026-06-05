-- Complete electricity tiered tariffs and ensure current-month water tariff is available.
-- VAT: 18%, Late penalty: 5% on all tariffs (WASAC-style defaults).

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'ELECTRICITY', 'TIERED', 150.00, 101.00, 500.00, 3000.00, 18.00, 5.00,
       '2026-01-01', NULL, 1, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'ELECTRICITY' AND tariff_type = 'TIERED'
      AND min_consumption = 101.00 AND max_consumption = 500.00
);

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'ELECTRICITY', 'TIERED', 200.00, 501.00, 99999.00, 3000.00, 18.00, 5.00,
       '2026-01-01', NULL, 1, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'ELECTRICITY' AND tariff_type = 'TIERED'
      AND min_consumption = 501.00 AND max_consumption = 99999.00
);

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'WATER', 'FLAT', 550.00, NULL, NULL, 2000.00, 18.00, 5.00,
       '2026-06-01', NULL, 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'WATER' AND tariff_type = 'FLAT' AND version = 2
);

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'ELECTRICITY', 'TIERED', 130.00, 0.00, 100.00, 3000.00, 18.00, 5.00,
       '2026-06-01', NULL, 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'ELECTRICITY' AND tariff_type = 'TIERED'
      AND version = 2 AND min_consumption = 0.00 AND max_consumption = 100.00
);

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'ELECTRICITY', 'TIERED', 160.00, 101.00, 500.00, 3000.00, 18.00, 5.00,
       '2026-06-01', NULL, 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'ELECTRICITY' AND tariff_type = 'TIERED'
      AND version = 2 AND min_consumption = 101.00 AND max_consumption = 500.00
);

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
SELECT 'ELECTRICITY', 'TIERED', 210.00, 501.00, 99999.00, 3000.00, 18.00, 5.00,
       '2026-06-01', NULL, 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'
WHERE NOT EXISTS (
    SELECT 1 FROM tariffs
    WHERE meter_type = 'ELECTRICITY' AND tariff_type = 'TIERED'
      AND version = 2 AND min_consumption = 501.00 AND max_consumption = 99999.00
);
