# CliniQ — Clinic Queue Management System

**JJCET Final-Year IT 48-Hour Build Challenge — Option A (Full Stack — Hospital Management System)**

A privacy-first digital clinic queue application for a two-doctor outpatient clinic. The front desk registers arriving patients and issues atomic daily queue numbers, each doctor calls and completes only their own queue, and waiting patients view a live public waiting-room screen showing queue numbers only.

---

## 1. Live Public URL & Demo Sign-In Arrangement

- **Live URL:** `[PENDING DEPLOYMENT — insert verified HTTPS URL before submission]`
- **Demo Accounts (Usernames Only — Passwords Never Committed to Git):**
  - Front Desk 1: `frontdesk1` (role: `FRONT_DESK`)
  - Front Desk 2: `frontdesk2` (role: `FRONT_DESK`)
  - Doctor 1: `doctor1` (role: `DOCTOR` — Dr. Priya Nair, General Medicine)
  - Doctor 2: `doctor2` (role: `DOCTOR` — Dr. Karthik Raja, Pediatrics)

> **Security & Submission Note:** Rule 3 prohibits committing passwords or reusable credentials in the repository, while Deliverable 1 expects test sign-ins for reviewers. Passwords are supplied at runtime strictly via environment variables (`DEMO_*_PASSWORD` with `APP_DEMO_SEED_ENABLED=true`). Provide the intentionally public fictional demo passwords separately in your TPO submission cover note rather than committing them to Git.

---

## 2. Technology Stack

- **Backend:** Java 17, Spring Boot 3.5.0, Spring Web, Spring Security, Spring Data JPA, Hibernate (`ddl-auto=validate`), Spring JDBC, Bean Validation, Flyway, MySQL Connector/J, Maven Wrapper (`mvnw` / `mvnw.cmd`).
- **Database:** MySQL 8.0 (`clinic_queue_db`) with 6 least-privilege MySQL accounts, SQL views, `SQL SECURITY DEFINER` stored procedures, and InnoDB row locking.
- **Frontend:** HTML5, CSS3 (Flexbox + Grid), Vanilla JavaScript (`fetch()`), zero frontend frameworks.

---

## 3. Security & Privacy Architecture

1. **Authentication & Sessions:** BCrypt password hashing, server-side HTTP session cookies (`CLINIC_SESSION`, `HttpOnly`, `SameSite=Lax`, `Secure` in HTTPS prod), and CSRF protection (`X-XSRF-TOKEN`) on all `POST` endpoints including login/logout.
2. **Database-Enforced Isolation (No `root` at Runtime):**
   - `clinic_auth` — `SELECT` only on `v_auth_principals`.
   - `clinic_public` — `SELECT` only on `v_public_queue_display` (queue numbers & doctor labels only; zero access to `patients`, `users`, or `queue_entries`).
   - `clinic_front_desk` — `SELECT` on `doctors`; `SELECT, INSERT` on `patients` & `queue_entries`; `SELECT, INSERT, UPDATE` on `queue_counters` (zero access to `users`).
   - `clinic_doctor_1` / `clinic_doctor_2` — `SELECT` only on `v_doctor_1_queue` / `v_doctor_2_queue` and `EXECUTE` only on `sp_doctor_1_*` / `sp_doctor_2_*`.
3. **Concurrency Safety:** Front-desk registration executes `INSERT IGNORE INTO queue_counters` + `SELECT ... FOR UPDATE` inside a single `@Transactional` boundary backed by `UNIQUE (queue_date, queue_number)`.

---

## 4. Local Setup & Running

### Prerequisites
- Java 17+
- MySQL Server 8.0 running on port `3306`

### Step 1: Configure Environment Variables
```powershell
Copy-Item .env.example .env
# Edit .env and replace all <SET_...> placeholders with local test passwords
```

### Step 2: Create `clinic_queue_db` and Least-Privilege MySQL Users
```powershell
.\scripts\setup-local-db.ps1
```
*(Or in MySQL Workbench, set `@mig_pw`, `@auth_pw`, `@public_pw`, `@fd_pw`, `@doc1_pw`, `@doc2_pw` and run `db/setup/01_create_database_and_users.sql`.)*

### Step 3: Load `.env` and Run the Application
```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^([^#][^=]+)=(.*)$') { [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process') }
}
.\mvnw.cmd spring-boot:run
```
Open:
- Landing page: `http://localhost:8080/`
- Public waiting-room screen: `http://localhost:8080/display.html`
- Staff login: `http://localhost:8080/login.html`

---

## 5. Testing

- **Unit & MVC Security Tests (no DB required):**
  ```powershell
  .\mvnw.cmd test
  ```
- **Real MySQL Concurrency & Permission Denial Tests (requires `.env` + MySQL 8.0):**
  ```powershell
  .\scripts\run-mysql-tests.ps1
  ```

---

## 6. Known Limitations & Unfinished Items

- **Public Deployment:** Hosting configuration (`Dockerfile`, healthcheck, HTTPS forward headers) is ready; live deployment URL must be provisioned and verified before submission (see `docs/DEPLOYMENT-GUIDE.md`).
- **Two-Doctor Fixed Isolation:** Database views and stored procedures are tailored to the clinic's two doctors (`id=1`, `id=2`). Adding a third doctor would require a new Flyway migration and DB principal.
- **Stretch Goals (S1–S4):** Tamil translation toggle, browser speech synthesis, QR self check-in, and patients-per-hour report are intentionally deferred until all mandatory tests pass on the live deployment.

---

## 7. Documentation Index

- [PRD (2-Page)](docs/PRD.md)
- [Blueprint & Data Model (1-Page)](docs/BLUEPRINT.md)
- [Formal Test Sheet (1-Page)](docs/TEST-SHEET.md)
- [Requirement Compliance (2-Page)](docs/REQUIREMENT-COMPLIANCE.md)
- [AI Usage Log (1-Page)](docs/AI-LOG.md)
- [API Reference & Postman](docs/API-AND-POSTMAN.md)
- [Deployment Guide](docs/DEPLOYMENT-GUIDE.md)
- [Presentation & Viva Guide](docs/PRESENTATION-GUIDE.md)
