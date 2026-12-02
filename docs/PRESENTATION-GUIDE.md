# Technical Presentation & Viva Preparation Guide

**Format:** 10 minutes presentation + 5 minutes questions & live code change/deploy.  
**Setup 10 minutes before your slot:** Open your public HTTPS URL (and `/display.html` on your phone), GitHub repository, code editor, and hosting dashboard.

---

## 1. Ten-Minute Presentation Script

### Minutes 0:00 – 2:00 | Client Problem, Users & PRD
- State the clinic's problem in plain words: two doctors, handwritten queue slips, patients repeatedly interrupting the front desk, and the need to hide patient names on the waiting-room screen.
- Introduce the 3 users: **Front Desk** (signs in, registers patients), **Doctor** (signs in, manages only their own queue), **Waiting Patients** (public screen, no sign-in).
- Highlight 2–3 sharp client assumptions from `docs/PRD.md`: clinic-wide daily sequence resetting at midnight IST (`Asia/Kolkata`), at most one `IN_PROGRESS` patient per doctor, and strict out-of-scope boundaries (no billing, pharmacy, or EHR).

### Minutes 2:00 – 7:00 | Live Demo on the Public Link
Keep two browser windows (or laptop + phone) side-by-side:
1. Open `/display.html` on your **phone** — point out zero personal details and the `Live · Auto-updating` indicator.
2. Sign in as `frontdesk1` on `/login.html` -> lands on `/front-desk.html`.
3. Register 2 fictional patients for Doctor 1 and 1 for Doctor 2 -> show automatic queue numbers `#1`, `#2`, `#3` (no editable queue field) and today's list with `registered_at`.
4. Open an incognito window, sign in as `doctor1` -> show Doctor 1 sees only `#1` and `#2` (not Doctor 2's `#3`).
5. Click **Call Next** -> `#1` moves to Current Consultation (`called_at` recorded), and within 2 seconds the phone's `/display.html` updates automatically without reloading!
6. Click **Done** -> `#1` moves to `COMPLETED` (`completed_at` recorded); show `/front-desk.html` Today's List now has all 3 timestamps (`registered`, `called`, `completed`).
7. **Show refusal live:** Try opening `/api/doctor/queue?doctorId=2` while signed in as `doctor1` -> `403 FORBIDDEN`. Open `/api/public/display` in DevTools -> numbers & labels only.

### Minutes 7:00 – 10:00 | Architecture, Security & AI Use
- Show `docs/BLUEPRINT.md` diagram: single Spring Boot app + MySQL 8.0 + 6 least-privilege DB accounts (`clinic_public` can only `SELECT` `v_public_queue_display`, `clinic_doctor_1`/`2` only call `sp_doctor_1_*` / `sp_doctor_2_*`).
- Explain concurrency protection (`INSERT IGNORE` + `SELECT ... FOR UPDATE` + `UNIQUE(queue_date, queue_number)`).
- Summarize deployment + honest AI log (`docs/AI-LOG.md` — tools used, rejected suggestion, personal fix).

---

## 2. Q&A Cheat Sheet (Simple English Answers)

1. **Why did you choose Spring Boot?**  
   It gives us production-ready REST APIs, Spring Security sessions/CSRF, Bean Validation, JPA, and Flyway migrations in one cohesive Java application.
2. **Why did you choose MySQL?**  
   MySQL 8.0 InnoDB supports ACID transactions, row-level `FOR UPDATE` locking, unique constraints, and fine-grained `GRANT` permissions on views and stored procedures.
3. **What is a REST API?**  
   A standard HTTP interface where the frontend sends JSON requests (`GET`, `POST`) to URLs like `/api/front-desk/patients` and receives JSON responses with status codes (`200`, `201`, `400`, `401`, `403`, `409`).
4. **What is MVC?**  
   Model-View-Controller: Controllers (`@RestController`) handle HTTP requests, Services/Models hold business rules and data entities, and the static HTML/JS acts as the client View.
5. **What is dependency injection?**  
   Instead of classes creating dependencies with `new`, Spring creates and passes them into constructors (constructor injection), making code cleaner and easy to unit-test with mocks.
6. **What is JPA?**  
   Jakarta Persistence API — a Java specification that maps Java classes (`Patient`, `QueueEntry`) to database tables without writing repetitive SQL for basic CRUD.
7. **What is Hibernate?**  
   The ORM library inside Spring Data JPA that implements JPA, runs SQL against MySQL, and validates our schema (`ddl-auto=validate`).
8. **How does authentication work?**  
   `POST /api/auth/login` checks the username via `v_auth_principals` (`clinic_auth` pool), verifies the password against the BCrypt hash, and stores the principal in an `HttpOnly` server-side session cookie (`CLINIC_SESSION`).
9. **How does authorization work?**  
   `SecurityFilterChain` restricts `/front-desk.html` & `/api/front-desk/**` to `ROLE_FRONT_DESK` and `/doctor.html` & `/api/doctor/**` to `ROLE_DOCTOR`, backed by MySQL-level `GRANT`s.
10. **How do you prevent duplicate queue numbers?**  
    Inside a `@Transactional` method, we initialize the day row with `INSERT IGNORE`, lock `queue_counters` with `SELECT ... FOR UPDATE`, increment the number, and enforce `UNIQUE (queue_date, queue_number)` in MySQL.
11. **What is a database transaction?**  
    An all-or-nothing unit of work (`@Transactional`). Either the counter update, patient insert, and queue entry insert all commit together, or all roll back on failure.
12. **What is a race condition?**  
    When two simultaneous requests read the same value (e.g., last number `4`) at the same time and both try to issue `5`.
13. **What is pessimistic locking?**  
    `SELECT ... FOR UPDATE` locks the database row immediately when read so a second concurrent transaction must wait until the first commits.
14. **What is a unique constraint?**  
    `UNIQUE (queue_date, queue_number)` is a database rule that rejects duplicate queue numbers on the same day even if application code ever made a mistake.
15. **How does the public display update automatically?**  
    `display.js` runs a `setTimeout` `fetch('/api/public/display')` loop every 2 seconds and updates the DOM via `textContent` without reloading the page.
16. **How is patient privacy enforced in the database?**  
    The public endpoint uses the `clinic_public` MySQL user, which has `SELECT` privilege *only* on `v_public_queue_display` (a view without names, ages, mobiles, or patient IDs) and zero access to base tables.
17. **How do you prevent cross-doctor access?**  
    API endpoints take doctor identity strictly from the server session (rejecting manipulated `doctorId` params with `403`), and MySQL routes Doctor 1 and Doctor 2 to separate DB accounts (`clinic_doctor_1`, `clinic_doctor_2`) that only have access to their own view and stored procedures.
18. **What happens when two front desks register simultaneously?**  
    Both transactions run `INSERT IGNORE`; the first locks `queue_counters` `FOR UPDATE` and issues `N+1`, while the second waits briefly and then receives `N+2` with zero duplicates.
19. **What happens when a doctor clicks Call Next twice?**  
    The frontend disables the button while in flight, and `sp_doctor_N_call_next` locks the doctor row `FOR UPDATE`, sees an `IN_PROGRESS` patient already exists, and refuses the second request (`409 Conflict`).
20. **What happens when the application restarts?**  
    All patients, queue entries, counters, and timestamps are persisted in MySQL `clinic_queue_db`, so refreshing or restarting keeps all queues intact.
21. **Why did you use polling instead of WebSocket?**  
    2-second polling over standard HTTPS is simpler, stateless for public displays, recovers automatically after brief mobile/Wi-Fi drops, and satisfies "within a few seconds" reliably.
22. **What are the limitations?**  
    Fixed to two doctors (`id=1`, `id=2`) for the database-level isolation views/procedures; requires a MySQL host that allows `CREATE USER` and `GRANT`; stretch features (Tamil UI, voice, QR self check-in, hourly analytics) are not yet added.
23. **Which parts did you implement or modify yourself?**  
    Be ready to walk through your exact personal fix/feature from `docs/AI-LOG.md` and demonstrate it live!

---

## 3. Practice Exercises for the Live Code-Change Test

Practice making each of these small edits cleanly, running `.\mvnw.cmd test`, and redeploying:
1. Change the public display polling interval in `src/main/resources/static/js/display.js` (`POLL_INTERVAL_MS = 2000` -> `3000`).
2. Add a summary count badge (e.g., `"Total Today: N"`) in `front-desk.html` + `front-desk.js` from the returned `items.length`.
3. Update the `clinic-footer` text in `index.html` or `display.html`.
4. Add a new validation rule or helpful error message in `RegisterPatientRequest.java`.
