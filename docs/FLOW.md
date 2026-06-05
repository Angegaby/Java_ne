# Spring Boot Story Flow

```mermaid
flowchart TD
    seed[Admin seeded in DB via Flyway]
    login[Admin logs in - JWT badge]
    staff[Admin creates Operator and Finance]
    staffEmail[Welcome email with temp password]
    custReg[Customer registers - OTP sent]
    custVerify[Customer verifies OTP - account created]
    meter[Admin/Operator assigns meters]
    reading[Operator captures monthly reading]
    autoBill[Bill auto-generated UNPAID]
    trigger[DB trigger creates notification]
    approve[Finance approves bill]
    pay[Customer/Finance records payment]
    paid[Bill PAID + payment notification]

    seed --> login --> staff --> staffEmail
    custReg --> custVerify
    staff --> meter
    custVerify --> meter
    meter --> reading --> autoBill --> trigger --> approve --> pay --> paid
    paid --> reading
```

## Role Responsibilities
| Role | Actions |
|------|---------|
| Admin | Seeded first, creates staff, configures tariffs, manages system |
| Operator | Captures meter readings (triggers auto billing) |
| Finance | Approves bills, records payments |
| Customer | OTP registration, views own bills, pays approved bills |
