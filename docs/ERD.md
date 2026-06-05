# Entity Relationship Diagram (ERD)

## Entities and Relationships

```
users (1) ----< user_roles >---- (N) roles
users (1) ---- (0..1) customers

customers (1) ----< (N) meters
meters (1) ----< (N) meter_readings
meters (1) ----< (N) bills
customers (1) ----< (N) bills
meter_readings (1) ---- (1) bills

bills (1) ----< (N) payments
customers (1) ----< (N) notifications
bills (0..1) ----< (N) notifications

users (1) ----< (N) audit_logs
```

## Key Constraints
- `customers.national_id` UNIQUE
- `customers.email` UNIQUE
- `meters.meter_number` UNIQUE
- `meter_readings (meter_id, billing_month, billing_year)` UNIQUE
- `bills.bill_reference` UNIQUE
- `bills (meter_id, billing_month, billing_year)` UNIQUE
- `payments.reference_number` UNIQUE

## Audit Fields
All major entities include: `created_at`, `updated_at`, `created_by`, `updated_by`.

## Database Routine
PostgreSQL trigger `trg_bill_notification` inserts a notification automatically when a bill is inserted.
