INSERT INTO roles (name) VALUES
    ('ROLE_ADMIN'),
    ('ROLE_OPERATOR'),
    ('ROLE_FINANCE'),
    ('ROLE_CUSTOMER');

-- Default admin: angegaby200@gmail.com / Hello@2026 (password set at startup by AdminPasswordInitializer)
INSERT INTO users (full_name, email, phone_number, password, status, created_at, updated_at, created_by, updated_by)
VALUES (
    'Ange Gaby',
    'angegaby200@gmail.com',
    '0780000000',
    '{noop}PLACEHOLDER',
    'ACTIVE',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    'system',
    'system'
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'angegaby200@gmail.com' AND r.name = 'ROLE_ADMIN';

INSERT INTO tariffs (meter_type, tariff_type, price_per_unit, min_consumption, max_consumption,
                     fixed_charge, vat_percentage, penalty_percentage, effective_from, effective_to,
                     version, status, created_at, updated_at, created_by, updated_by)
VALUES
    ('WATER', 'FLAT', 500.00, NULL, NULL, 2000.00, 18.00, 5.00, '2026-01-01', NULL, 1, 'ACTIVE',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('ELECTRICITY', 'TIERED', 120.00, 0.00, 100.00, 3000.00, 18.00, 5.00, '2026-01-01', NULL, 1, 'ACTIVE',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');
