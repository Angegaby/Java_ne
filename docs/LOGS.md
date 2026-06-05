# Where to Find Logs

## 1. Application logs (Spring Boot)

When running with **Docker**:

```powershell
docker compose logs app
docker compose logs -f app          # follow live
docker logs utility-billing-app     # same container
```

When running **locally** (`.\mvnw.cmd spring-boot:run`):

- Logs print to the **terminal/console** where you started the app.
- There is **no log file** by default (Logback console appender only).

Log levels: controlled by Spring Boot defaults (`INFO` for `NE.JAVA` and framework).

---

## 2. Database logs (PostgreSQL)

```powershell
docker compose logs postgres
docker logs utility-billing-db
```

SQL errors (e.g. foreign key violations) appear here **and** in the app logs.

---

## 3. Audit trail (business actions)

User actions (login, bill generation, payment, tariff change) are stored in the **`audit_logs`** table — not in a file.

View in PostgreSQL:

```powershell
docker exec -it utility-billing-db psql -U postgres -d utility_billing -c "SELECT id, action, description, created_at FROM audit_logs ORDER BY id DESC LIMIT 20;"
```

---

## 4. Maven test logs

After `.\mvnw.cmd test`:

| Output | Location |
|--------|----------|
| Test summary | Terminal |
| Per-test reports | `target/surefire-reports/*.txt` and `*.xml` |

---

## 5. OTP / email when mail is disabled

In **tests** (`app.mail.enabled=false`), OTP codes are **not emailed** — read them from the `otp_verifications` table or integration test repository.

In **Docker** with mail enabled, OTP goes to the customer email inbox.

---

## 6. Export database snapshot

```powershell
.\scripts\export-database.ps1
```

Creates `database-export-YYYYMMDD-HHmmss.sql` in the project root (gitignored).
