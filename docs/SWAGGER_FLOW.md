# Complete Swagger Testing Guide (Step by Step)

This guide assumes you know nothing about the system. Follow every step in order.

## Before you start

1. Make sure Docker is running and the app is up:
   ```powershell
   cd "c:\Users\RCA_USER_22\Desktop\NE\JAVA\JAVA"
   docker compose up --build
   ```
2. Wait until you see: `Started JavaApplication`
3. Open Swagger in your browser: **http://localhost:8080/swagger-ui.html**

---

## How Swagger authentication works

Many endpoints need a **JWT token** (a long text string returned after login).

1. Call a login or verify-otp endpoint first
2. In the response, copy the value of `data.token`
3. Click the green **Authorize** button (top right of Swagger)
4. Paste **only the token** (do not type `Bearer`)
5. Click **Authorize**, then **Close**

To switch user (Admin → Operator → Customer), login as that user again, copy the new token, and **Authorize** again.

---

## Customer signup and token (important)

**Flow:**
1. `POST /auth/signup` → OTP sent to email (no token yet)
2. `POST /auth/customer/verify-otp` → account created **and JWT returned**

**Why a token on verify-otp?**
OTP verification proves the email is real, so the system logs the customer in immediately. This is normal for exam projects.

**You can also login separately:**
After step 2, you may ignore the verify token and call `POST /auth/login` with the same email/password. Both tokens work the same way.

---

## Default admin (already in database)

| Field | Value |
|-------|-------|
| Email | `angegaby200@gmail.com` |
| Password | `Hello@2026` |

Passwords are stored **hashed (BCrypt)** in the database — never plain text.

---

# PART 1 — Admin login

### Step 1: Login as Admin

- Section: **Authentication**
- Endpoint: `POST /api/v1/auth/login`
- Click **Try it out**
- **No Authorize needed** (this is public)

**Request body:**
```json
{
  "email": "angegaby200@gmail.com",
  "password": "Hello@2026"
}
```

**Click Execute**

**Expected response (200):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "type": "Bearer",
    "userId": 1,
    "fullName": "Ange Gaby",
    "email": "angegaby200@gmail.com",
    "roles": ["ROLE_ADMIN"],
    "mustChangePassword": false
  }
}
```

**Action:** Copy `data.token` → click **Authorize** → paste token → Authorize.

---

# PART 2 — Admin creates staff

### Step 2: Create Operator

- Section: **Users**
- Endpoint: `POST /api/v1/users`
- **Authorize:** Admin token required

**Request body:**
```json
{
  "firstName": "Jean",
  "lastName": "Operator",
  "email": "operator@utility.rw",
  "phoneNumber": "0788111111",
  "status": "ACTIVE",
  "roles": ["ROLE_OPERATOR"]
}
```

Notes:
- `password` is **optional** — system auto-generates a temporary password and emails it
- Allowed roles for admin-created users: `ROLE_OPERATOR`, `ROLE_FINANCE` only (not CUSTOMER)

**Expected:** 200 success. Check email for temporary password.

---

### Step 3: Create Finance user

**Request body:**
```json
{
  "firstName": "Marie",
  "lastName": "Finance",
  "email": "finance@utility.rw",
  "phoneNumber": "0788222222",
  "status": "ACTIVE",
  "roles": ["ROLE_FINANCE"]
}
```

---

### Step 4: Operator first login + change password

1. **Authorize:** click **Logout** or clear token (lock icon)
2. `POST /api/v1/auth/login` with operator email + temp password from email

**Request body:**
```json
{
  "email": "operator@utility.rw",
  "password": "PASTE_TEMP_PASSWORD_FROM_EMAIL"
}
```

If `mustChangePassword: true`:

3. **Authorize** with operator token
4. `POST /api/v1/auth/change-password`

```json
{
  "currentPassword": "PASTE_TEMP_PASSWORD_FROM_EMAIL",
  "newPassword": "Operator@2026"
}
```

Repeat login for Finance if needed (`Finance@2026`).

---

# PART 3 — Customer signup (OTP)

### Step 5: Customer signup (send OTP)

- Endpoint: `POST /api/v1/auth/signup`
- **No Authorize** (public)

Use a **real email you can open**:

```json
{
  "firstName": "Alice",
  "lastName": "Uwase",
  "nationalId": "1199880012345678",
  "email": "angegaby200@gmail.com",
  "phoneNumber": "0788123456",
  "address": "Kigali, Rwanda",
  "dateOfBirth": "1998-05-15",
  "password": "Customer@123"
}
```

**Expected (200):**
```json
{
  "success": true,
  "message": "OTP sent to email. Verify to complete signup.",
  "data": {
    "email": "angegaby200@gmail.com",
    "message": "OTP sent to your email...",
    "expiresAt": "..."
  }
}
```

**No token yet** — check your email for 6-digit OTP (expires in 10 minutes).

---

### Step 6: Verify OTP (create account + optional token)

- Endpoint: `POST /api/v1/auth/customer/verify-otp`
- **No Authorize** (public)

```json
{
  "email": "angegaby200@gmail.com",
  "otpCode": "123456"
}
```

Replace `123456` with the OTP from your email.

**Expected:** Account created + JWT in `data.token`.

**Optional:** Use this customer token in Authorize, OR login separately in Step 7.

---

### Step 7 (optional): Customer login instead of verify token

```json
{
  "email": "angegaby200@gmail.com",
  "password": "Customer@123"
}
```

---

# PART 4 — Assign meter to customer

### Step 8: Get customer ID

- **Authorize:** Admin or Operator token (not Customer — customers only see themselves)
- `GET /api/v1/customers`
- Click **Try it out**

**What to enter in Swagger:**

| Field | What to put | Required? |
|-------|-------------|-----------|
| `keyword` | Part of **name**, **email**, **national ID**, or **phone** | No (leave empty to list all) |
| `status` | Leave empty, or pick `ACTIVE` | No |
| `from` | Leave empty | No |
| `to` | Leave empty | No |
| `page` | `0` (first page) | Yes |
| `size` | `20` (how many results) | Yes |
| `sort` | **Leave completely empty** (do not use `string`) | No |

**Keyword examples** (if customer signed up as Alice Uwase):

- `Alice` — matches full name
- `Uwase` — matches full name
- `angegaby200@gmail.com` — matches email (use the email from signup)
- `1199880012345678` — matches national ID
- `0788123456` — matches phone

**Important:** The customer must have completed **verify-otp** (Step 6). Signup alone does not create the customer record yet.

Find the customer in `data.content[]` and note the `id` (e.g. `1`).

---

# PART 4B — Tariffs (Admin, before billing)

Tariffs control how bills are calculated when an operator captures a meter reading.  
The database is **pre-seeded** with full water and electricity configuration (migrations `V2` + `V6`):

**WATER (FLAT)** — VAT **18%**, late penalty **5%**, service charge **2000 FRW**

| version | pricePerUnit | effectiveFrom | Used for billing |
|---------|--------------|---------------|------------------|
| 1 | 500 FRW/m³ | 2026-01-01 | Jan–May 2026 |
| 2 | 550 FRW/m³ | 2026-06-01 | June 2026 onward |

**ELECTRICITY (TIERED)** — VAT **18%**, late penalty **5%**, service charge **3000 FRW**

| version | tier (units) | pricePerUnit | effectiveFrom |
|---------|--------------|--------------|---------------|
| 1 | 0 – 100 | 120 FRW | 2026-01-01 |
| 1 | 101 – 500 | 150 FRW | 2026-01-01 |
| 1 | 501 – 99999 | 200 FRW | 2026-01-01 |
| 2 | 0 – 100 | 130 FRW | 2026-06-01 |
| 2 | 101 – 500 | 160 FRW | 2026-06-01 |
| 2 | 501 – 99999 | 210 FRW | 2026-06-01 |

You do **not** need to manually create tariffs before testing readings — they are already in the database.

**Roles:** Only **Admin** can create/update tariffs. **Admin** and **Finance** can read them.

Use your **Admin token** from Step 1 for all tariff steps below.

---

### Step 8b: List tariffs

- Section: **Tariffs**
- `GET /api/v1/tariffs`
- **Authorize:** Admin token

| Field | What to put |
|-------|-------------|
| `meterType` | Leave empty (all types), or `WATER` / `ELECTRICITY` |
| `status` | Leave empty, or `ACTIVE` |
| `page` | `0` |
| `size` | `20` |
| `sort` | **Leave empty** |

**Expected:** `data.content[]` includes **8 tariff rows** (water + electricity tiers). Filter `meterType=WATER` to see 2 rows, `meterType=ELECTRICITY` to see 6 rows.

---

### Step 8c: Get one tariff

- `GET /api/v1/tariffs/{id}`
- Path `id`: `1` (water flat tariff)

**Expected:** Full tariff details including `version`, `vatPercentage`, `penaltyPercentage`.

---

### Step 8d: Create a new tariff version (FLAT water)

Use this when you want a **new price** for the current billing month.  
Creating a tariff always adds a **new version** (it does not overwrite the old row).

- `POST /api/v1/tariffs`

```json
{
  "meterType": "WATER",
  "tariffType": "FLAT",
  "pricePerUnit": 550,
  "fixedCharge": 2000,
  "vatPercentage": 18,
  "penaltyPercentage": 5,
  "effectiveFrom": "2026-06-01",
  "status": "ACTIVE"
}
```

**Rules:**
- `effectiveFrom` cannot be **before the first day of the current month** (e.g. in June 2026 use `2026-06-01` or later)
- `pricePerUnit` must be **> 0**
- `vatPercentage` must be **0–100**
- `fixedCharge` and `penaltyPercentage` cannot be negative
- For `FLAT` tariffs, leave `minConsumption` and `maxConsumption` empty

**Expected:** `201`/`200` with `data.version` = `2` (next version for WATER).

**Wrong-date example** (should return 400):
```json
"effectiveFrom": "2025-12-01"
```
Message: `Tariff effective date cannot be before the current billing month`

---

### Step 8e: Create a tiered electricity tariff (optional)

Use this to test **TIERED** pricing with consumption ranges.

- `POST /api/v1/tariffs`

```json
{
  "meterType": "ELECTRICITY",
  "tariffType": "TIERED",
  "pricePerUnit": 150,
  "minConsumption": 101,
  "maxConsumption": 300,
  "fixedCharge": 3000,
  "vatPercentage": 18,
  "penaltyPercentage": 5,
  "effectiveFrom": "2026-06-01",
  "status": "ACTIVE"
}
```

**Rules:**
- `minConsumption` must be **less than** `maxConsumption`
- Tier ranges must **not overlap** an existing active tier for the same meter type and date  
  (seeded tier is `0–100`, so `101–300` is valid)

**Overlap example** (should return 400):
```json
"minConsumption": 50,
"maxConsumption": 150
```
Message: `Tariff tier ranges must not overlap with existing tiers`

---

### Step 8f: Update a tariff

- `PUT /api/v1/tariffs/{id}`
- Path `id`: id from Step 8d (e.g. `3`)
- Same body shape as create; change e.g. `pricePerUnit` to `575`

**Expected:** Updated tariff returned with same `id` and `version`.

---

### Step 8g: Finance read-only check (optional)

1. Login as Finance (Step 11 credentials work here too)
2. **Authorize** with Finance token
3. `GET /api/v1/tariffs` → should succeed
4. `POST /api/v1/tariffs` → should return **403 Forbidden** (Admin only)

**When tariffs matter:** Step 10 (capture reading) auto-generates a bill using the **active tariff** for the meter type on the reading date.

---

### Step 9: Create meter

- Section: **Meters**
- `POST /api/v1/meters`
- **Authorize:** Admin or Operator token

```json
{
  "customerId": 1,
  "meterNumber": "WM-10001",
  "meterType": "WATER",
  "installationDate": "2026-01-15",
  "status": "ACTIVE"
}
```

Rules:
- `meterNumber`: `WM-10001` for water, `EM-10001` for electricity
- `meterType`: `WATER` or `ELECTRICITY`
- `status`: `ACTIVE`, `INACTIVE`, or `DISCONNECTED`

**Save** `data.id` from response (meter id, e.g. `1`).

---

# PART 5 — Capture reading (bill auto-generated)

### Step 10: Capture meter reading

- Section: **Meter Readings**
- `POST /api/v1/meter-readings`
- **Authorize:** Operator token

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

Rules:
- `currentReading` must be **greater than** `previousReading`
- Only **one reading per meter per month/year**
- `readingDate` cannot be in the future
- Meter must be **ACTIVE**

**Expected:** Response includes both `reading` and `bill` (status: **UNPAID**).

**Save** `data.bill.id` (e.g. `1`).

---

# PART 6 — Finance approves bill

### Step 11: Login as Finance

```json
{
  "email": "finance@utility.rw",
  "password": "Finance@2026"
}
```

**Authorize** with Finance token.

---

### Step 12: Approve bill

- Section: **Bills**
- `PATCH /api/v1/bills/{id}/approve`
- Set `id` = bill id from Step 10 (e.g. `1`)
- No request body

**Expected:** Bill status becomes **APPROVED**.

Only **FINANCE** role can approve (not Operator).

---

# PART 7 — Record payment

### Step 13: Record payment (Finance/Admin records on behalf of customer)

In this exam system, **customers do not call the payment API directly**.
The **Finance** or **Admin** user records the payment after the customer pays (cash, MoMo, bank, etc.).

- Section: **Payments**
- `POST /api/v1/payments`
- **Authorize:** Finance or Admin token

```json
{
  "billId": 1,
  "amountPaid": 15000,
  "paymentMethod": "MOMO",
  "paymentDate": "2026-06-05",
  "referenceNumber": "MOMO-123456"
}
```

Rules:
- Bill must be **APPROVED** first (not UNPAID)
- `amountPaid` must be **> 0**
- Cannot overpay the bill balance
- `paymentMethod`: `MOMO`, `BANK`, `CARD`, or `CASH`
- `paymentDate` cannot be in the future
- `referenceNumber` must be unique

**Expected in payment response:**
- `billStatus`: **PAID** (full payment) or **PARTIALLY_PAID** (partial)
- `billOutstandingBalance`: remaining amount (0 if fully paid)

**Verify bill updated:** `GET /api/v1/bills/{id}` — status should match payment response.

Customer receives **email + in-app notification** when payment is recorded.

---

### Step 14: Search payments

- `GET /api/v1/payments`
- **Authorize:** Finance, Admin, or Customer token

| Field | What to put |
|-------|-------------|
| `keyword` | Leave **empty** to list all, or search by `referenceNumber` / bill reference (e.g. `MOMO-123456`) |
| `method` | Leave empty, or `MOMO`, `BANK`, `CARD`, `CASH` |
| `billId` | Leave empty, or bill id from Step 12 |
| `customerId` | Leave empty (Finance/Admin); customers only see their own payments automatically |
| `from` / `to` | Leave empty |
| `createdFrom` / `createdTo` | Leave empty |
| `page` | `0` |
| `size` | `20` |
| `sort` | **Leave empty** |

**Expected:** `data.content[]` includes the payment from Step 13 with `billStatus` and `billOutstandingBalance`.

---

### Notification status explained

| Status | Meaning |
|--------|---------|
| `PENDING` | Notification saved, email **not yet sent** (old records before fix) |
| `SENT` | Email was sent to customer (`sentAt` has timestamp) |
| `FAILED` | Email failed — check Gmail/mail config |

After rebuild, new bill and payment notifications are **emailed automatically** and marked `SENT`.

### Step 13b: List operators (Admin)

- `GET /api/v1/users/operators`
- **Authorize:** Admin token
- `page=0`, `size=20`, leave `sort` empty

---

# PART 8 — Verify notifications

### Step 14: List notifications

- `GET /api/v1/notifications`
- **Authorize:** Customer, Finance, or Admin token
- `page=0`, `size=20`, leave **sort empty** (do not use `string`)
- Optional: `customerId=1`, `status=SENT`

You should see bill-generated and payment-received notifications with `status: SENT` after emails are dispatched.

---

# Validation examples (what you will see now)

### National ID with letters
Request: `"nationalId": "11998800123456AB"`

Response:
```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "nationalId": "National ID must not contain letters"
  }
}
```

### Bad date month
Request: `"dateOfBirth": "2003-19-15"`

Response:
```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "dateOfBirth": "Invalid month in date of birth. Month must be between 1 and 12: 19"
  }
}
```

### Phone with letters
Request: `"phoneNumber": "078ABC1234"`

Response:
```json
{
  "data": {
    "phoneNumber": "Phone number must not contain letters"
  }
}
```

---

# Full validation reference

| Field | Rules |
|-------|-------|
| **National ID** | Digits only, exactly 16, unique |
| **Phone** | Rwanda format `07[2389]XXXXXXX`, unique |
| **Email** | Valid format, unique |
| **Password** | 8+ chars, upper, lower, digit, special (@#$!%*?&) |
| **Date of birth** | YYYY-MM-DD, past date, age ≥ 18 |
| **OTP** | 6 digits only |
| **Meter number** | `WM-#####` or `EM-#####`, unique |
| **Meter type** | WATER, ELECTRICITY |
| **Meter status** | ACTIVE, INACTIVE, DISCONNECTED |
| **Reading** | current > previous, one per month, no future date |
| **Tariff** | price > 0, VAT 0–100%, no negative charges, no overlapping tiers |
| **Bill** | unique per meter/month/year, amount ≥ 0 |
| **Payment** | amount > 0, no overpayment, bill must be approved first |
| **Finance approval** | Finance role only, cannot approve twice |

---

# Quick role reference

| Role | Main actions |
|------|----------------|
| ADMIN | Create staff, manage tariffs, full access |
| OPERATOR | Create customers/meters, capture readings |
| FINANCE | Approve bills, record payments |
| CUSTOMER | View own bills, payments, notifications |

---

# Troubleshooting

| Problem | Fix |
|---------|-----|
| 401 Unauthorized | Click Authorize and paste a fresh token |
| 403 Forbidden | Wrong role — login as the correct user |
| OTP expired | Signup again (OTP lasts 10 minutes) |
| Bill payment rejected | Finance must approve bill first |
| Email not received | Check spam; confirm `app.mail.enabled=true` in Docker |
| Customer delete returns 500/400 | Customer has meters, readings, or bills — **hard delete is blocked**. Use `PUT /api/v1/customers/{id}` and set `"status": "INACTIVE"` instead. Only customers with **no** meters or bills can be deleted. |
| Payment search 500 error | Leave `keyword` empty; set `page=0`, `size=20`, leave `sort` empty. Rebuild Docker after code updates. |
| Tariff create rejected | `effectiveFrom` must be current month or later; check VAT 0–100%; tier ranges must not overlap |
| Tariff update rejected on date | **PUT** can keep an older `effectiveFrom` if unchanged; only changing the date to a past month is blocked |
| List/search 500 error | Set `page=0`, `size=20`, and leave `sort` **empty** (never `string`) |
