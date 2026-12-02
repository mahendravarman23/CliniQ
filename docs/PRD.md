# Product Requirements Document (PRD) — CliniQ (Clinic Queue Management System)

**Project:** Option A — Full Stack — Hospital Management System (Clinic Queue)  
**Challenge:** JJCET Final-Year IT 48-Hour Build Challenge (Vortex Digital Solutions)  
**Deadline:** Wednesday, 2 December 2026, 5:00 PM IST  

---

## 1. Client Problem Statement

> “We are a small clinic with two doctors. Patients arrive, we write a number on a slip, and they keep asking the desk when their turn is. I want the desk to give a number, the doctor to call the next patient, and a screen in the waiting room that shows who is being seen. Nobody's name should be on that screen.”

Paper queue slips create uncertainty at the waiting area, interrupt the front desk repeatedly, and risk exposing patient details if names are called or displayed publicly. The clinic needs a lightweight, privacy-first digital queue system connecting the front desk, both doctors, and the waiting-room screen.

---

## 2. Target Users

| User | Authentication | Primary Responsibility |
| :--- | :--- | :--- |
| **Front Desk** | Required (`FRONT_DESK` role) | Registers arriving patients, selects one of the two doctors, issues the auto-generated queue number, and views today's patient list and status timestamps. |
| **Doctor** | Required (`DOCTOR` role) | Views only their own assigned queue, calls the next waiting patient (`Call Next`), marks the active consultation complete (`Done`), and views today's own patient list. |
| **Waiting Patients** | Anonymous (no sign-in) | Views the public waiting-room screen showing each doctor's current queue number and next three waiting numbers, with zero personal details exposed. |

---

## 3. Ten Client Questions and Labelled Assumptions

Because direct client clarification routes through the Training and Placement Officers, every unanswered operational detail below is recorded explicitly as an **Assumed Answer** for review.

| # | Question to Ask the Client | Assumed Answer (Explicit Implementation Assumption) |
| :--- | :--- | :--- |
| 1 | Should queue numbers be shared clinic-wide (1, 2, 3...) across both doctors or numbered separately per doctor? | **Assumed:** Clinic-wide sequential integers (`1, 2, 3...`) per day so every patient holds one unambiguous slip number across the clinic. |
| 2 | When do queue numbers reset? | **Assumed:** Daily at midnight in the clinic timezone (`Asia/Kolkata`); each clinic day starts at `1`. |
| 3 | Can two front-desk staff register patients at the same time? | **Assumed:** Yes. Two `FRONT_DESK` accounts are supported, and the database guarantees no duplicate queue numbers under concurrent submissions. |
| 4 | Can a patient be registered without a mobile number or age (e.g., an infant or elderly patient)? | **Assumed:** All four fields (`name`, `age`, `mobile`, `doctor`) are mandatory on the form as stated in the brief; age accepts `0–120`, mobile accepts a 10-digit Indian synthetic number (`6–9` prefix). |
| 5 | Can the same mobile number register more than once in a day (e.g., parent registering two children)? | **Assumed:** Yes. Mobile numbers are not unique in the database so family members can share a contact number. |
| 6 | Can a doctor call a second patient while one consultation is still `IN_PROGRESS`? | **Assumed:** No. A doctor can have at most one patient `IN_PROGRESS` at a time and must press **Done** before pressing **Call Next**. |
| 7 | Does the clinic need patient skipping, no-show cancellation, or emergency priority jumping? | **Assumed:** No. Patients are strictly served FIFO (`WAITING -> IN_PROGRESS -> COMPLETED`) as specified in the brief. |
| 8 | What should appear on the waiting-room screen to distinguish the two doctors? | **Assumed:** Generic clinical labels such as `Doctor 1 (General Medicine)` and `Doctor 2 (Pediatrics)` or fictional doctor names (`Dr. Priya Nair`, `Dr. Karthik Raja`)—never patient information. |
| 9 | How quickly must the waiting-room screen update after a doctor clicks Call Next or Done? | **Assumed:** Within 2–3 seconds via automatic Fetch API polling every 2 seconds without reloading the page. |
| 10 | Should historical records from previous days remain in the database while the dashboard focuses on today? | **Assumed:** Yes. All records persist in MySQL; staff "Today's Patients" views filter by `queue_date = CURRENT_DATE` in `Asia/Kolkata`. |

---

## 4. Mandatory Functional Requirements (Testable)

1. **R1 — Sign-in with Two Roles:** Secure username/password authentication using BCrypt hashes and Spring Security HTTP sessions with CSRF protection for `FRONT_DESK` and `DOCTOR` roles; invalid credentials rejected; private routes and APIs blocked when unauthenticated or unauthorized.
2. **R2 — Patient Registration & Automatic Queue Number:** Front desk submits `name`, `age`, `mobile`, and `doctor` (dropdown of the two doctors). Server validates input, verifies the doctor, atomically issues the next daily clinic-wide queue number via MySQL transaction + row lock + `UNIQUE (queue_date, queue_number)`, saves `WAITING` status and `registered_at`, and rejects manual queue numbers.
3. **R3 — Doctor's Own Queue, Call Next & Done:** Authenticated doctor sees only their own queue (`IN_PROGRESS`, `WAITING`, `COMPLETED` for today), calls the earliest `WAITING` patient (`called_at` recorded), and marks the current `IN_PROGRESS` patient `COMPLETED` (`completed_at` recorded). Cross-doctor access and invalid transitions are refused at both API and database levels.
4. **R4 — Public Waiting-Room Display:** Unauthenticated display shows both doctors' current queue number and next 3 waiting numbers in large typography, polling every ~2 seconds, handling empty queues, `< 3` waiting patients, network drops (marking stale state clearly), and automatic recovery without full page reload.
5. **R5 — Patient Privacy & Database-Level Security:** Public display and public API return queue numbers and doctor labels only—no names, ages, mobiles, or internal patient IDs in HTML, JSON, JS state, or browser storage. Separate restricted MySQL accounts, views, and stored procedures enforce public and per-doctor isolation inside MySQL.
6. **R6 — Today's Patient List & Timestamps:** Authorized staff view today's records (`Asia/Kolkata`) with queue number, name, age, mobile, assigned doctor, status, `registered_at`, `called_at`, and `completed_at` persisted in MySQL across refreshes and restarts. Front desk sees all today's registrations; each doctor sees only their own.

---

## 5. Deliberately Out of Scope (Not Building)

- Billing, invoicing, or online payments
- Pharmacy inventory, prescriptions, diagnosis notes, or Electronic Health Records (EHR)
- Insurance workflows or appointment slot booking
- Ward/bed management or AI chatbots
- Mandatory Admin management dashboard (only 2 authenticated roles: `FRONT_DESK` and `DOCTOR`)
- Queue skipping, cancellation, or priority overrides (unless explicitly added after mandatory verification)

---

## 6. How Success Will Be Verified

- **10 Formal Test Cases (`docs/TEST-SHEET.md`):** Covering login/roles, registration, concurrent dual-desk numbering (including day-start race), Call Next, Done & Today's list, live display auto-update, cross-doctor refusal, anonymous privacy & MySQL permission denial, invalid input/state transition refusal, and mobile live-URL persistence.
- **Public Live Verification:** Every mandatory workflow tested end-to-end on the deployed HTTPS URL on both desktop and mobile phone browsers prior to 2 December 2026, 5:00 PM IST.
