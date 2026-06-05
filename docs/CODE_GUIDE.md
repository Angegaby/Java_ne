# Code Guide (For Exam Presentation)

## Package structure

| Package | Purpose |
|---------|---------|
| `controller` | REST API endpoints — receives HTTP requests, returns JSON |
| `service` | Business logic and validations |
| `repository` | Database access (JPA) |
| `entity` | Database table mappings |
| `dto.request` | Incoming API data with field validations |
| `dto.response` | Outgoing API data |
| `security` | JWT authentication and role checks |
| `validation` | Custom validators (national ID, phone, password) |
| `exception` | Global error handling |
| `config` | Spring Boot configuration (security, admin seed) |
| `util` | Helpers (mappers, formatters, validation utils) |
| `enums` | Fixed values (roles, bill status, payment method) |

## Key flows

1. **Auth** — `AuthController` → `AuthService` / `CustomerRegistrationService`
2. **Bills** — Reading captured → `BillService.generateBillFromReading` → DB trigger creates notification → app emails customer
3. **Payments** — Finance records payment → bill status updated → notification emailed

## Notification status

- `PENDING` — saved in database, email not sent yet (legacy/trigger-only records get emailed on next bill dispatch)
- `SENT` — email delivered to customer
- `FAILED` — email attempt failed (check mail config)

## Validations

Field validations: `@Valid` on controllers + custom validators in `validation` package.
Business validations: `ValidationUtils` and service-layer checks.
