# Complete Project Study & Interview Guide — CliniQ

Use this guide together with `docs/PRESENTATION-GUIDE.md` to understand every folder, file, class, method, and interview question in **CliniQ (Clinic Queue Management System)**.

---

## 1. The Big Picture (5-Layer Architecture)

Every request follows this exact path from the browser to MySQL and back:

1. **Frontend (`src/main/resources/static/`):** HTML5 pages + CSS3 + Vanilla JS (`fetch()`).
2. **Security Gate (`SecurityConfig`):** Checks session cookie (`CLINIC_SESSION`), role (`ROLE_FRONT_DESK` / `ROLE_DOCTOR`), and CSRF token (`X-XSRF-TOKEN`).
3. **Controller (`controller/`):** Receives HTTP requests, runs Bean Validation (`@Valid`), extracts the authenticated user from the server session, and calls a Service.
4. **Service (`service/`):** Implements business rules, `@Transactional` boundaries, `Asia/Kolkata` date calculation, and maps entities/rows to safe DTOs.
5. **Repository & MySQL (`repository/` + `DataSourceConfig`):** Executes SQL using **6 separate least-privilege MySQL connection pools** (`clinic_mig`, `clinic_auth`, `clinic_public`, `clinic_front_desk`, `clinic_doctor_1`, `clinic_doctor_2`) so MySQL itself enforces who can read/write what.

---

## 2. File-by-File Purpose & Key Functions

### A. Build, Config, Setup & Deployment (Root, `db/setup/`, `scripts/`)

| File | Purpose | Key Details |
| :--- | :--- | :--- |
| `pom.xml` | Maven build & dependencies | Spring Boot `3.5.0`, Java `17`, Web, Security, Data JPA, JDBC, Validation, Flyway (`flyway-core`, `flyway-mysql`), MySQL Connector/J, `maven-surefire-plugin` with ByteBuddy `-javaagent`. |
| `mvnw` / `mvnw.cmd` | Maven Wrapper scripts | Runs Maven `3.9.6` without requiring global Maven installation. |
| `run.cmd` | Local dev shortcut | Runs `scripts/run-local.ps1` so `.\run` starts the app cleanly. |
| `Dockerfile` / `.dockerignore` | Cloud container build | Multi-stage build (`maven:3.9.6-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine`), runs as non-root `appuser`, healthchecks `/api/health`. |
| `.env.example` / `.env` | Environment template vs local secrets | `.env.example` has `<SET_...>` placeholders (committed). `.env` holds actual local passwords (excluded from Git via `.gitignore`). |
| `src/main/resources/application.properties` | Central Spring Boot config | Configures server port (`${PORT:${SERVER_PORT:8080}}`), `Asia/Kolkata` timezone, 6 datasource URLs/pools from env vars, `spring.jpa.hibernate.ddl-auto=validate`, Flyway, cookie hardening, and `app.demo-seed.*` flags. |
| `db/setup/01_create_database_and_users.sql` | DBA setup script (no hardcoded passwords) | Creates `clinic_queue_db` and creates/updates the 6 MySQL users (`CREATE USER IF NOT EXISTS` + `ALTER USER ... IDENTIFIED BY`) using session variables. |
| `db/setup/02_grant_runtime_privileges.sql` | Standalone privilege script | Reference script showing exact `GRANT` statements for the 5 runtime MySQL accounts. |
| `scripts/setup-local-db.ps1` | Windows DB init/sync helper | Reads `.env`, prompts for `root` password securely, runs `01_create_database_and_users.sql`, checks `$LASTEXITCODE`, verifies all 6 accounts with `SELECT 1;`. |
| `scripts/run-local.ps1` | Windows app runner | Loads `.env`, checks port `8080` is free, optionally enables `APP_DEMO_SYNC_PASSWORDS=true` via `-SyncDemoPasswords`, runs `.\mvnw.cmd spring-boot:run`. |
| `scripts/run-mysql-tests.ps1` | Real MySQL IT runner | Loads `.env`, sets `CLINIC_MYSQL_IT_ENABLED=true`, runs `MySqlSecurityAndConcurrencyIntegrationTest`. |

---

### B. Flyway SQL Migrations (`src/main/resources/db/migration/`)

Flyway runs these automatically in order (`V1 -> V2 -> V3`) using `clinic_mig` (`@FlywayDataSource`):

1. **`V1__create_schema.sql`** — Creates the 5 InnoDB tables & constraints:
   - `users` (`id`, `username` UNIQUE, `password_hash`, `role`, `enabled`, `created_at`)
   - `doctors` (`id`, `user_id` UNIQUE FK -> `users`, `display_label`, `active`)
   - `patients` (`id`, `name`, `age`, `mobile`, `created_at`)
   - `queue_counters` (`queue_date` PK, `last_issued_number`)
   - `queue_entries` (`id`, `patient_id` FK, `doctor_id` FK, `queue_number`, `queue_date`, `status`, `registered_at`, `called_at`, `completed_at`) with `UNIQUE (queue_date, queue_number)` and two indexes.
2. **`V2__create_views_and_procedures.sql`** — Creates database-enforced isolation objects (`SQL SECURITY DEFINER`):
   - `v_auth_principals`: Joins `users` + `doctors` for login lookup (`clinic_auth`).
   - `v_public_queue_display`: Joins `doctors` + active/waiting `queue_entries` only — **excludes `patients` completely** (`clinic_public`).
   - `v_doctor_1_queue` / `v_doctor_2_queue`: Hardcoded `WHERE qe.doctor_id = 1` / `= 2`.
   - `sp_doctor_call_next_internal` & `sp_doctor_done_internal`: Internal helpers (not granted to doctors) that lock the `doctors` row `FOR UPDATE`, check state rules (`ALREADY_IN_PROGRESS`, `QUEUE_EMPTY`, `NO_ACTIVE_PATIENT`), and transition `WAITING -> IN_PROGRESS -> COMPLETED`.
   - `sp_doctor_1_call_next`, `sp_doctor_1_done`, `sp_doctor_2_call_next`, `sp_doctor_2_done`: Public wrappers with **no `doctor_id` input parameter**.
3. **`V3__grant_runtime_privileges.sql`** — Grants exact least-privilege permissions (`SELECT`, `INSERT`, `UPDATE`, `EXECUTE`) to the 5 runtime accounts (zero passwords).

---

### C. Configuration & Security (`config/`, `security/`, `exception/`)

| Class | Key Methods & What They Do |
| :--- | :--- |
| `QueueManagementApplication` | `main()` — Boots Spring Boot (`@SpringBootApplication`). |
| `DataSourceConfig` | Defines 6 HikariCP `DataSource`s + `JdbcTemplate`s + `PlatformTransactionManager`s (`migration*`, `@Primary frontDesk*` + JPA `entityManagerFactory`, `auth*`, `public*`, `doctor1*`, `doctor2*`). |
| `SecurityConfig` | `passwordEncoder()` (`BCryptPasswordEncoder`), `authenticationManager()`, `securityContextRepository()` (`HttpSessionSecurityContextRepository`), `securityFilterChain()` (permits public routes/display, locks `/front-desk.html` + `/api/front-desk/**` to `FRONT_DESK`, `/doctor.html` + `/api/doctor/**` to `DOCTOR`, enables `CookieCsrfTokenRepository` + `SpaCsrfTokenRequestHandler`, returns `401`/`403` JSON for `/api/**`). |
| `ClinicUserPrincipal` | Implements Spring Security `UserDetails`; stores `userId`, `username`, `passwordHash`, `role`, `enabled`, `doctorId`, `doctorLabel`, and `ROLE_<role>` authority. |
| `ClinicUserDetailsService` | `loadUserByUsername(username)` — Queries `v_auth_principals` via `authJdbcTemplate` (`clinic_auth`). |
| `DemoUserInitializer` | `run()` -> `seedUserIfConfigured()` + `ensureDoctorRow()` — Seeds `frontdesk1`, `frontdesk2`, `doctor1` (`id=1`), `doctor2` (`id=2`) when `APP_DEMO_SEED_ENABLED=true`. Only updates existing BCrypt hashes when `APP_DEMO_SYNC_PASSWORDS=true`. |
| `GlobalExceptionHandler` | `@RestControllerAdvice` translating `AccessDeniedException` -> `403`, `MethodArgumentNotValidException` -> `400`, `IllegalArgumentException` -> `400`, `IllegalStateException` -> `409`. |

---

### D. Entities, Enums & DTOs (`entity/`, `enums/`, `dto/`)

- **Enums:** `Role` (`FRONT_DESK`, `DOCTOR`), `QueueStatus` (`WAITING`, `IN_PROGRESS`, `COMPLETED`).
- **Entities (Front Desk JPA):** `Doctor` (`userId` mapped as plain `Long` so `clinic_front_desk` never touches `users`), `Patient`, `QueueCounter`, `QueueEntry`.
- **DTOs:**
  - Auth: `LoginRequest`, `AuthUserResponse`
  - Front Desk: `DoctorOptionResponse`, `RegisterPatientRequest` (no queue-number field!), `PatientRegistrationResponse`, `StaffQueueItemResponse`
  - Doctor: `DoctorDashboardResponse`, `DoctorCurrentResponse`, `DoctorActionResponse`
  - Public Display: `PublicDisplayResponse`, `PublicDoctorQueueDto` (numbers & doctor labels only — zero PII)

---

### E. Controllers, Services & Repositories

1. **`HealthController`** (`GET /api/health`) — Returns `status: "UP"`, `timezone: "Asia/Kolkata"`, current clinic & UTC time.
2. **`AuthController`** (`/api/auth/...`):
   - `csrf()` (`GET /api/auth/csrf`) — Returns CSRF token.
   - `login()` (`POST /api/auth/login`) — Authenticates via `AuthenticationManager`, saves `SecurityContext` into `HttpSession`, returns role + `redirectUrl` (or `401 INVALID_CREDENTIALS`).
   - `logout()` (`POST /api/auth/logout`) — Invalidates session via `SecurityContextLogoutHandler`.
   - `me()` (`GET /api/auth/me`) — Returns current session user (`401` if anonymous).
3. **`FrontDeskController` -> `RegistrationService` -> JPA Repositories** (`/api/front-desk/...`):
   - `getDoctors()` -> `getActiveDoctors()` -> `DoctorRepository.findByActiveTrueOrderByIdAsc()`.
   - `registerPatient()` -> `@Transactional registerPatient()`: validates active doctor, calls `QueueCounterRepository.initializeDayIfAbsent(today)` (`INSERT IGNORE`), locks row via `findByQueueDateForUpdate(today)` (`SELECT ... FOR UPDATE`), increments counter, saves `Patient` + `QueueEntry` (`WAITING`, `registered_at`).
   - `getTodaysPatients()` -> `QueueEntryRepository.findTodayEntries(today, doctorIdFilter)` (`JOIN FETCH` ordered by `queueNumber ASC`).
4. **`DoctorQueueController` -> `DoctorQueueService` -> `MySqlDoctorQueueRepository`** (`/api/doctor/...`):
   - `extractPrincipal()` + `rejectCrossDoctorParameter()` + `rejectCrossDoctorBody()` enforce session identity and return `403` on manipulated IDs.
   - `getDashboard()`, `getCurrentPatient()`, `getTodaysPatients()` query `v_doctor_1_queue` or `v_doctor_2_queue` via `doctor1JdbcTemplate` / `doctor2JdbcTemplate`.
   - `callNext()` and `markDone()` call `sp_doctor_N_call_next` / `sp_doctor_N_done` using `SimpleJdbcCall` inside `doctorNTransactionManager`.
5. **`PublicDisplayController` -> `PublicDisplayService` -> `MySqlPublicDisplayRepository`** (`GET /api/public/display`):
   - `fetchActiveAndWaitingRows()` queries `v_public_queue_display` via `publicJdbcTemplate` (`clinic_public`).
   - `getCurrentDisplay()` filters today (`Asia/Kolkata`), extracts each doctor's `IN_PROGRESS` number and first 3 `WAITING` numbers, and returns `Cache-Control: no-store`.

---

### F. Frontend (`src/main/resources/static/`)

| File | Role | Key JS Functions |
| :--- | :--- | :--- |
| `index.html` | Landing page | Navigation links to `/display.html` and `/login.html`. |
| `css/styles.css` | Shared responsive CSS | Flexbox + CSS Grid layouts, healthcare palette, password toggle icon styles, dark high-contrast display board, stale-state dimming. |
| `js/api.js` | Shared Fetch + CSRF helper | `ensureCsrfToken()`, `request()` (attaches `X-XSRF-TOKEN`), `getCurrentUser()`, `logout()`, `showMessage()`, `formatClinicTime()` (`Asia/Kolkata`). |
| `login.html` + `js/login.js` | Staff sign-in page | Checks existing session, toggles show/hide password eye icon, submits `POST /api/auth/login`, redirects by server role. |
| `front-desk.html` + `js/front-desk.js` | Front Desk dashboard | `loadDoctors()`, `loadTodaysPatients()`, form submit handler (locks button during flight, shows issued `#queueNumber`, renders table safely via `textContent`). |
| `doctor.html` + `js/doctor.js` | Doctor dashboard | `loadQueue()`, `renderDashboard()`, `performAction()` for **Call Next** and **Done**, updates `Current Consultation`, `Waiting Queue`, and `Today's History`. |
| `display.html` + `js/display.js` | Public waiting-room screen | `pollDisplay()` (`2000ms` `setTimeout` loop + `4000ms` `AbortController`), `renderBoards()`, `setConnectionOnline()`, `setConnectionOffline()` (dims stale numbers on network loss). |

---

## 3. End-to-End Flows to Explain on Whiteboard

1. **Simultaneous Front Desk Registration:**
   - Desk 1 and Desk 2 submit `POST /api/front-desk/patients` at the exact same time -> `RegistrationService.registerPatient()` runs inside `@Transactional` -> `INSERT IGNORE` creates today's `queue_counters` row safely -> `SELECT ... FOR UPDATE` locks that row -> Desk 1 gets `#1` and commits -> Desk 2 wakes up, reads `1`, gets `#2`, and commits. `UNIQUE (queue_date, queue_number)` backs it up in MySQL.
2. **Doctor Calls Next -> Public Screen Updates:**
   - Doctor 1 clicks **Call Next** -> `DoctorQueueController` verifies session `doctorId = 1` -> `MySqlDoctorQueueRepository` uses `clinic_doctor_1` pool -> `sp_doctor_1_call_next` locks `doctors.id = 1`, moves earliest `WAITING` row to `IN_PROGRESS` with `called_at` -> within 2 seconds, `display.js` polls `GET /api/public/display` (`clinic_public` reading `v_public_queue_display`) and updates `#nowServing` without page reload.

---

## 4. HR & Panel Interview Questions (Beyond Technical Definitions)

1. **Tell me about CliniQ in 60 seconds.**  
   *"I built CliniQ, a Clinic Queue Management System for a small clinic with two doctors. Previously, the clinic wrote queue numbers on paper slips, patients kept interrupting the front desk, and waiting-room displays risked exposing names. CliniQ uses Spring Boot + MySQL 8.0 + Vanilla JS to automate daily sequential queue numbering with concurrency locking, isolate each doctor to their own queue, update a numbers-only public screen every 2 seconds, and enforce role and privacy permissions directly inside MySQL using 6 restricted database accounts, views, and stored procedures."*
2. **How did you decide what NOT to build?**  
   *"Under a 48-hour deadline, scope discipline matters. Following the client brief, I documented explicit exclusions in `docs/PRD.md`—no billing, pharmacy, prescriptions, EHR, appointments, or admin panel—so all time went into security, concurrency safety, and reliability."*
3. **What was the toughest bug or technical challenge you faced and fixed?**  
   - *Database credential & BCrypt sync issue:* When `.env` changed after initial setup, `CREATE USER IF NOT EXISTS` didn't update existing MySQL passwords (`Error 1045`), and `DemoUserInitializer` preserved old BCrypt hashes. We fixed it with `ALTER USER`, exit-code + login verification in `setup-local-db.ps1`, and an explicit opt-in `-SyncDemoPasswords` flag (`APP_DEMO_SYNC_PASSWORDS`) so production passwords stay safe.
   - *MySQL stored procedure `NOT FOUND` trap:* In MySQL procedures, `SELECT ... INTO` on an empty queue throws SQLSTATE `02000` unless a `DECLARE CONTINUE HANDLER FOR NOT FOUND` is declared.
4. **How did you use AI responsibly?**  
   *"I used Google Antigravity as an engineering pair-programmer to structure milestones, scaffold boilerplate, and write tests, while I reviewed the PRD assumptions, security design, `.env` credential handling, and tested every flow myself. As logged in `docs/AI-LOG.md`, I can trace and modify every layer live."*
5. **What if the clinic hires a 3rd doctor next month?**  
   *"Today, `clinic_doctor_1` and `clinic_doctor_2` use dedicated MySQL views/procedures for strict 2-doctor DB isolation. To scale to `N` doctors dynamically, we would bind `doctor_id` context in a server-verified session/procedure—while still keeping `clinic_public` completely separated."*
6. **If a manager asks you to make a small change live during the review, how will you handle it?**  
   *"I will locate the exact layer (Frontend CSS/JS, DTO validation, Service rule, or Controller), make the minimal edit, run `.\mvnw.cmd test` to ensure no regressions, commit with a clear message, and push/redeploy so the live public link reflects the change."*
