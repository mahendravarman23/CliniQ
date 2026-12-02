# Architecture Blueprint & Data Model — CliniQ (Clinic Queue Management System)

## 1. Screens, Users & Routes

| Screen / Route | Intended User | Auth Required | Backend API Endpoints Used |
| :--- | :--- | :--- | :--- |
| `/` (`index.html`) | All visitors | Public | `GET /api/health` |
| `/login.html` | Front Desk & Doctors | Public | `POST /api/auth/login`, `GET /api/auth/me` |
| `/front-desk.html` | Front Desk (`FRONT_DESK`) | Yes (`FRONT_DESK`) | `GET /api/front-desk/doctors`, `POST /api/front-desk/patients`, `GET /api/front-desk/patients/today`, `POST /api/auth/logout` |
| `/doctor.html` | Doctor 1 & Doctor 2 (`DOCTOR`) | Yes (`DOCTOR`) | `GET /api/doctor/queue`, `POST /api/doctor/call-next`, `POST /api/doctor/done`, `GET /api/doctor/patients/today`, `POST /api/auth/logout` |
| `/display.html` | Waiting Patients | Public (No sign-in) | `GET /api/public/display` (2-second Fetch API polling) |

---

## 2. System Architecture & Data Flow

```mermaid
flowchart LR
    FD["Front Desk Browser<br/>(/front-desk.html)"] -->|Session + CSRF| SEC["Spring Security<br/>(Session + BCrypt + RBAC)"]
    DOC["Doctor 1 / 2 Browser<br/>(/doctor.html)"] -->|Session + CSRF| SEC
    PUB["Waiting Room TV / Phone<br/>(/display.html)"] -->|GET /api/public/display| PUBC["PublicDisplayController"]

    SEC --> FDC["FrontDeskController<br/>(Role: FRONT_DESK)"]
    SEC --> DOCC["DoctorQueueController<br/>(Role: DOCTOR)"]
    SEC --> AUTHS["AuthService<br/>(clinic_auth pool)"]

    FDC --> FDS["RegistrationService<br/>(clinic_front_desk pool)"]
    DOCC --> DOCS["DoctorQueueService<br/>(clinic_doctor_1 / clinic_doctor_2 pool)"]
    PUBC --> PUBS["PublicDisplayService<br/>(clinic_public pool)"]

    AUTHS -->|"SELECT v_auth_principals"| DB[(MySQL 8.0<br/>clinic_queue_db)]
    FDS -->|"INSERT patients, queue_entries<br/>FOR UPDATE queue_counters"| DB
    DOCS -->|"SELECT v_doctor_N_queue<br/>CALL sp_doctor_N_call_next / done"| DB
    PUBS -->|"SELECT v_public_queue_display"| DB
```

---

## 3. Relational Data Model (MySQL 8.0)

```mermaid
erDiagram
    USERS ||--o| DOCTORS : "maps to (0..1)"
    DOCTORS ||--o{ QUEUE_ENTRIES : "assigned"
    PATIENTS ||--o{ QUEUE_ENTRIES : "queued as"
    QUEUE_COUNTERS ||--o{ QUEUE_ENTRIES : "daily sequence"

    USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        enum role "FRONT_DESK | DOCTOR"
        boolean enabled
        datetime created_at
    }
    DOCTORS {
        bigint id PK
        bigint user_id UK,FK
        varchar display_label
        boolean active
    }
    PATIENTS {
        bigint id PK
        varchar name
        int age
        varchar mobile
        datetime created_at
    }
    QUEUE_ENTRIES {
        bigint id PK
        bigint patient_id FK
        bigint doctor_id FK
        int queue_number
        date queue_date
        enum status "WAITING | IN_PROGRESS | COMPLETED"
        datetime registered_at
        datetime called_at
        datetime completed_at
    }
    QUEUE_COUNTERS {
        date queue_date PK
        int last_issued_number
    }
```

### Queue-Number Uniqueness & Concurrency Rule
1. **Uniqueness Constraint:** `queue_entries` enforces `UNIQUE KEY uk_queue_date_number (queue_date, queue_number)` across both doctors for each clinic day (`Asia/Kolkata`).
2. **Atomic Generation Transaction:** Inside a single `@Transactional` boundary:
   - `INSERT IGNORE INTO queue_counters (queue_date, last_issued_number) VALUES (:today, 0)` safely initializes a new clinic day under concurrent first requests.
   - `SELECT last_issued_number FROM queue_counters WHERE queue_date = :today FOR UPDATE` acquires an InnoDB exclusive row lock.
   - Increment `nextNumber = last + 1`, `UPDATE queue_counters`, `INSERT INTO patients`, and `INSERT INTO queue_entries`. If any step fails, the entire transaction rolls back cleanly.

---

## 4. Database-Level Access-Control Matrix

Runtime traffic **never** connects as MySQL `root`. Five least-privilege MySQL principals isolate every role inside the database engine:

| MySQL Account | `users` | `doctors` | `patients` | `queue_entries` | `queue_counters` | Views & Stored Procedures |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `clinic_mig` (Setup/Flyway only) | ALL | ALL | ALL | ALL | ALL | Owns & defines all views and procedures |
| `clinic_auth` (Login only) | — | — | — | — | — | `SELECT` on `v_auth_principals` only |
| `clinic_public` (Display screen) | — | — | — | — | — | `SELECT` on `v_public_queue_display` only (numbers + labels only) |
| `clinic_front_desk` (Front Desk) | — | `SELECT` | `SELECT, INSERT` | `SELECT, INSERT` | `SELECT, INSERT, UPDATE` | None |
| `clinic_doctor_1` (Doctor 1) | — | — | — | — | — | `SELECT` on `v_doctor_1_queue`; `EXECUTE` on `sp_doctor_1_call_next`, `sp_doctor_1_done` |
| `clinic_doctor_2` (Doctor 2) | — | — | — | — | — | `SELECT` on `v_doctor_2_queue`; `EXECUTE` on `sp_doctor_2_call_next`, `sp_doctor_2_done` |

**Why Doctor Isolation Cannot Be Bypassed:** `sp_doctor_1_*` and `v_doctor_1_queue` bind `doctor_id = 1` inside SQL (`SQL SECURITY DEFINER`) with no `doctor_id` input parameter. Even if a compromised API call supplies `doctorId=2`, the server binds Doctor 1's authenticated session to the `clinic_doctor_1` MySQL connection, which has zero permissions on Doctor 2's view, procedures, or raw tables.
