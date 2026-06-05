-- User profile and security fields
ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS account_locked BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE users SET first_name = split_part(full_name, ' ', 1),
                 last_name = COALESCE(NULLIF(substring(full_name from position(' ' in full_name) + 1), ''), split_part(full_name, ' ', 1))
WHERE first_name IS NULL;

ALTER TABLE users ALTER COLUMN first_name SET NOT NULL;
ALTER TABLE users ALTER COLUMN last_name SET NOT NULL;

-- Customer enhancements
ALTER TABLE customers ADD COLUMN IF NOT EXISTS date_of_birth DATE;
CREATE UNIQUE INDEX IF NOT EXISTS uq_customers_phone ON customers(phone_number);

ALTER TABLE otp_verifications ADD COLUMN IF NOT EXISTS date_of_birth DATE;
ALTER TABLE otp_verifications ADD COLUMN IF NOT EXISTS first_name VARCHAR(255);
ALTER TABLE otp_verifications ADD COLUMN IF NOT EXISTS last_name VARCHAR(255);
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'otp_verifications' AND column_name = 'full_name'
    ) THEN
        UPDATE otp_verifications
        SET first_name = COALESCE(full_name, 'Customer'), last_name = 'User'
        WHERE first_name IS NULL;
        ALTER TABLE otp_verifications DROP COLUMN full_name;
    END IF;
END $$;
UPDATE otp_verifications SET first_name = 'Customer', last_name = 'User' WHERE first_name IS NULL;

-- Audit trail enrichment
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS old_value TEXT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS new_value TEXT;

-- Prevent duplicate bill-generation notifications per bill
CREATE UNIQUE INDEX IF NOT EXISTS uq_notifications_bill ON notifications(bill_id) WHERE bill_id IS NOT NULL;

-- Update seeded admin credentials
UPDATE users SET email = 'angegaby200@gmail.com',
                 full_name = 'Ange Gaby',
                 first_name = 'Ange',
                 last_name = 'Gaby',
                 phone_number = '0780000000',
                 must_change_password = FALSE,
                 account_locked = FALSE
WHERE email IN ('admin@utility.rw', 'angegaby200@gmail.com');
