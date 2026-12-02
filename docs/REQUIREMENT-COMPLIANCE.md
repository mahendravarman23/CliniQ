# Requirement Compliance & Architecture Explanation (2-Page Deliverable)

**Project:** CliniQ — Clinic Queue Management System (Option A — Hospital Management System)  
**Live URL:** `[INSERT VERIFIED HTTPS PUBLIC URL BEFORE SUBMISSION]`  
**Current Verification Note:** Automated unit & Spring MockMvc tests (`25/25` passing) verify controller/service/security logic; real MySQL integration tests (`MySqlSecurityAndConcurrencyIntegrationTest`) and live public-URL phone verification must be executed after local/cloud DB provisioning before final submission.

---

## 1. Option A Mandatory Requirements Traceability

| Req ID | Requirement Summary | What Was Implemented & How It Works | Source Files | Where to See on Live Link | Verification Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **R1** | Sign-in with two roles (`FRONT_DESK`, `DOCTOR`) | BCrypt password hashing; server-side HTTP session (`CLINIC_SESSION`, `HttpOnly`, `SameSite=Lax`); CSRF token (`X-XSRF-TOKEN`); `ClinicUserDetailsService` queries `v_auth_principals` via `clinic_auth` pool; server assigns dashboard redirect by role; private HTML & `/api/**` routes reject unauthorized roles (`401`/`403`). | `SecurityConfig.java`, `AuthController.java`, `ClinicUserDetailsService.java`, `ClinicUserPrincipal.java`, `DemoUserInitializer.java`, `login.html`, `login.js`, `api.js` | `/login.html`, `/front-desk.html`, `/doctor.html` | **Unit/MVC Verified** (`AuthControllerTest` 8/8 passed); Live browser pending |
| **R2** | Patient registration (`name`, `age`, `mobile`, `doctor`) & atomic auto queue number | `RegisterPatientRequest` validates fields and exposes no queue-number input. `RegistrationService.registerPatient` executes `INSERT IGNORE` + `SELECT ... FOR UPDATE` on `queue_counters` (`Asia/Kolkata` date) inside `@Transactional`, backed by `UNIQUE (queue_date, queue_number)`. | `FrontDeskController.java`, `RegistrationService.java`, `QueueCounterRepository.java`, `RegisterPatientRequest.java`, `front-desk.html`, `front-desk.js` | `/front-desk.html` (left registration card) | **Unit/MVC Verified** (`FrontDeskControllerTest` 5/5, `RegistrationServiceTest` 2/2); Live MySQL concurrency pending |
| **R3** | Doctor's own queue, `Call Next`, and `Done` | Doctor identity comes solely from authenticated session (`ClinicUserPrincipal.getDoctorId()`). Any manipulated `?doctorId=` or JSON `doctorId` returns `403`. `MySqlDoctorQueueRepository` routes Doctor 1/2 to separate MySQL pools calling `sp_doctor_N_call_next` and `sp_doctor_N_done` (`WAITING -> IN_PROGRESS -> COMPLETED`, locking doctor row `FOR UPDATE`). | `DoctorQueueController.java`, `DoctorQueueService.java`, `MySqlDoctorQueueRepository.java`, `V2__create_views_and_procedures.sql`, `doctor.html`, `doctor.js` | `/doctor.html` | **Unit/MVC Verified** (`DoctorQueueControllerTest` 4/4, `DoctorQueueServiceTest` 3/3); Live MySQL pending |
| **R4** | Public waiting-room display showing current + next 3 numbers & auto-update | Unauthenticated `/display.html` polls `GET /api/public/display` every `2000ms` via `fetch()` (`cache: "no-store"`, `4000ms` abort timeout). Handles empty queues, `< 3` waiting, network drops (dims UI & displays `Offline · Retrying...` stale warning), and automatic recovery without full page reload. | `PublicDisplayController.java`, `PublicDisplayService.java`, `MySqlPublicDisplayRepository.java`, `display.html`, `display.js`, `styles.css` | `/display.html` | **Unit/MVC Verified** (`PublicDisplayControllerTest` 1/1, `PublicDisplayServiceTest` 1/1); Live polling pending |
| **R5** | Patient privacy & database-level security | Public API uses `PublicDisplayResponse` containing only `doctorLabel`, `currentNumber`, `nextThreeNumbers`. `clinic_public` MySQL user has `SELECT` only on `v_public_queue_display` (zero grants on `patients`, `users`, `queue_entries`). `clinic_doctor_1`/`2` only access their own view & stored procedures. | `V2__create_views_and_procedures.sql`, `V3__grant_runtime_privileges.sql`, `01_create_database_and_users.sql`, `DataSourceConfig.java`, `PublicDisplayController.java` | `/display.html` + DevTools Network tab (`GET /api/public/display`) | **MVC Zero-PII Verified**; Live MySQL `GRANT` denial test ready (`run-mysql-tests.ps1`) |
| **R6** | Today's patient list & lifecycle timestamps | Records `registered_at`, `called_at`, `completed_at` (`TIMESTAMP(3)` UTC) and `queue_date` (`Asia/Kolkata`) in MySQL. Front desk sees all today's records (filterable by doctor); each doctor sees only their own via `v_doctor_N_queue`. | `QueueEntry.java`, `QueueEntryRepository.java`, `RegistrationService.java`, `DoctorQueueService.java`, `front-desk.html`, `doctor.html` | `/front-desk.html` (right table) & `/doctor.html` (bottom table) | **Unit/MVC Verified**; Live persistence check pending deployment |

---

## 2. Database Security, Concurrency & Privacy Guarantees

1. **Why MySQL Enforces Isolation:** Application endpoints never connect as MySQL `root`. Six separate HikariCP pools map each workflow to a least-privilege MySQL user (`clinic_mig`, `clinic_auth`, `clinic_public`, `clinic_front_desk`, `clinic_doctor_1`, `clinic_doctor_2`). Even direct SQL execution using `clinic_public` or `clinic_doctor_1` credentials is rejected by MySQL (`SELECT command denied`) when querying `patients` or Doctor 2's queue.
2. **How Concurrency Is Protected:** Simultaneous front-desk registrations (including the first registration of a new clinic day) execute `INSERT IGNORE` + `SELECT ... FOR UPDATE` on `queue_counters` inside a single transaction. Simultaneous `Call Next` clicks lock the doctor's row `FOR UPDATE` inside `sp_doctor_N_call_next`, preventing duplicate active consultations.
3. **Patient Privacy Protection:** Public HTML, JavaScript, JSON DTOs, and browser `localStorage`/`sessionStorage` never receive or hold patient names, ages, mobile numbers, or patient IDs.

---

## 3. Unfinished / Deferred Items

- **Public Live Deployment & End-to-End MySQL Run:** Must be executed and verified on the public HTTPS link (`TC01`–`TC10` in `docs/TEST-SHEET.md`).
- **Stretch Goals (S1–S4):** English/Tamil toggle, voice announcement, QR self check-in, and patients-per-doctor-per-hour analytics are intentionally not yet built so mandatory security and reliability remain the top priority.
