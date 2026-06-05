# Utility Billing System Backend

National Examination project for WASAC/REG utility billing (water and electricity postpaid).

## Tech Stack
- Java 21, Spring Boot 3.5.x, Maven
- PostgreSQL, Spring Data JPA, Flyway
- Spring Security + JWT
- Swagger/OpenAPI, Lombok, Java Mail, Actuator

## Quick Start

### With Docker
```bash
docker-compose up --build
```

### Local Development
1. Start PostgreSQL and create database `utility_billing`
2. Update `src/main/resources/application.properties` if needed
3. Run:
```bash
./mvnw spring-boot:run
```

## Default Admin (seeded)
- Email: `angegaby200@gmail.com`
- Password: `Hello@2026`

## API Docs
- Swagger UI: http://localhost:8080/swagger-ui.html
- API prefix: `/api/v1`

## Story Flow
1. **Admin** seeded in DB → logs in
2. **Admin** creates Operator & Finance → welcome email with temp password sent
3. **Customers** register via OTP (`/auth/customer/register` → `/auth/customer/verify-otp`)
4. **Operator** captures meter reading → bill auto-generated (UNPAID) + DB notification trigger
5. **Finance** approves bill → customer pays → PAID + payment notification

## Authentication
1. Staff/Admin: `POST /api/v1/auth/login`
2. Customers: register with OTP, then use returned JWT or login
3. In Swagger click **Authorize** and enter: `Bearer <token>`

## Email / OTP
Real Gmail SMTP is **enabled by default** (`app.mail.enabled=true` in `application.properties`).
Docker: mail settings are in `docker-compose.yml` under the `app` service `environment` block.
When mail is disabled (e.g. tests), OTP and staff credentials are **logged to console**.

## Testing
```bash
./mvnw test
```

Includes `FullApiIntegrationTest` — exercises every REST endpoint and key validations against a fresh Testcontainers database.

See **[docs/LOGS.md](docs/LOGS.md)** for where application, Docker, audit, and test logs live.

## Project Structure
Layered packages: `controller`, `service`, `repository`, `entity`, `dto`, `security`, `config`, `exception`, `util`, `enums`.

## Additions Beyond Exam Prompt
- API versioning prefix `/api/v1`
- `BillReferenceGenerator` and `MonthYearFormatter` utilities
- `AuditLogService` for key actions
- Actuator health/info endpoints for Docker readiness
- Testcontainers-based integration test bootstrap

## Export Database
```powershell
.\scripts\export-database.ps1
```
Creates `database-export-YYYYMMDD-HHMMSS.sql` from the Docker PostgreSQL container.

## Documentation
- [Complete Swagger Testing Guide](docs/SWAGGER_FLOW.md) — start here for step-by-step API testing
- [Code Guide for Exam Presentation](docs/CODE_GUIDE.md)
- [ERD Description](docs/ERD.md)
- [Spring Boot Flow](docs/FLOW.md)
- [API Endpoints](docs/API_ENDPOINTS.md)
- [Postman Flow](docs/POSTMAN_FLOW.md)
