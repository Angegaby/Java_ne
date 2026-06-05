# Sample Postman Testing Flow (Story Order)

## Chapter 1 & 2: Admin Login (Seeded in DB)
`POST /api/v1/auth/login`
```json
{
  "email": "admin@utility.rw",
  "password": "Admin@123"
}
```
Save `data.token` as `{{token}}`.

---

## Chapter 3: Admin Creates Staff (Operator & Finance)
`POST /api/v1/users` — Authorization: Bearer {{token}}

**Operator** (password optional — system generates temp password and emails it):
```json
{
  "fullName": "Jean Operator",
  "email": "operator@utility.rw",
  "phoneNumber": "0788111111",
  "status": "ACTIVE",
  "roles": ["ROLE_OPERATOR"]
}
```

**Finance**:
```json
{
  "fullName": "Marie Finance",
  "email": "finance@utility.rw",
  "phoneNumber": "0788222222",
  "status": "ACTIVE",
  "roles": ["ROLE_FINANCE"]
}
```

Check application logs for welcome email content when `app.mail.enabled=false`.

---

## Chapter 4: Customer Registers with OTP
**Step 1** — `POST /api/v1/auth/customer/register` (public)
```json
{
  "fullName": "Alice Uwase",
  "nationalId": "1199880012345678",
  "email": "alice@customer.rw",
  "phoneNumber": "0788123456",
  "address": "Kigali",
  "password": "Customer@123"
}
```
OTP is emailed (or logged when mail is disabled).

**Step 2** — `POST /api/v1/auth/customer/verify-otp` (public)
```json
{
  "email": "alice@customer.rw",
  "otpCode": "123456"
}
```
Returns JWT token for customer.

---

## Chapter 5: Assign Meter to Customer
`POST /api/v1/meters` — Admin/Operator token
```json
{
  "customerId": 1,
  "meterNumber": "WTR-0001",
  "meterType": "WATER",
  "installationDate": "2026-01-15",
  "status": "ACTIVE"
}
```

---

## Chapter 6: Operator Captures Reading (Bill Auto-Generated)
`POST /api/v1/meter-readings`
```json
{
  "meterId": 1,
  "previousReading": 100,
  "currentReading": 125,
  "readingDate": "2026-06-01",
  "billingMonth": 6,
  "billingYear": 2026
}
```
Response includes both `reading` and `bill` (status: **UNPAID**).
DB trigger also creates bill notification.

---

## Chapter 7: Tariffs (Already seeded — Admin can add new versions)
`GET /api/v1/tariffs`

---

## Chapter 9: Finance Approves Bill
`PATCH /api/v1/bills/{id}/approve`

---

## Chapter 10: Customer Pays Bill
`POST /api/v1/payments`
```json
{
  "billId": 1,
  "amountPaid": 15000,
  "paymentMethod": "MOMO",
  "paymentDate": "2026-06-10",
  "referenceNumber": "MOMO-123456"
}
```
Full payment → bill status **PAID**, notification:
> Dear Alice, your June/2026 payment has been received. Balance: 0 FRW.
