# AI Usage Log (1-Page Deliverable)

**Project:** CliniQ — Clinic Queue Management System (Option A)  
**Policy:** Honest record of AI assistance used during the 48-hour challenge. Placeholders below must be completed by the student with real personal examples before submission.

---

## 1. AI Tools Used

- **Google Antigravity** (agentic coding assistant used to plan milestones, draft Spring Boot/MySQL/Vanilla JS code, generate documentation drafts, and run automated unit/MVC tests).

---

## 2. Five Most Useful Prompts Used

1. **Architecture & Requirement Alignment:** *"Inspect the workspace, read `JJCET_48-Hour-Build-Challenge_Revised-Brief_30-Nov-2026.pdf`, separate authoritative requirements from implementation assumptions, and propose a Spring Boot + MySQL 8.0 architecture with database-level privacy enforcement."*
2. **MySQL Privilege Isolation:** *"Design least-privilege MySQL accounts (`clinic_auth`, `clinic_public`, `clinic_front_desk`, `clinic_doctor_1`, `clinic_doctor_2`), restricted views, and `SQL SECURITY DEFINER` stored procedures so neither the public display nor Doctor 1 can query raw patient tables or Doctor 2's queue."*
3. **Concurrency-Safe Queue Numbering:** *"Implement daily clinic-wide sequential queue generation (`Asia/Kolkata`) using `INSERT IGNORE` + `SELECT ... FOR UPDATE` inside a single `@Transactional` boundary with a `UNIQUE (queue_date, queue_number)` constraint."*
4. **Spring Security 6 Session + CSRF + Vanilla JS:** *"Configure session-based auth (`CLINIC_SESSION`), BCrypt hashing, CSRF protection (`CookieCsrfTokenRepository` + `SpaCsrfTokenRequestHandler`), and a clean Fetch API wrapper with zero patient PII in browser storage."*
5. **Resilient Public Polling Display:** *"Build a Vanilla JS `setTimeout` polling loop (2s interval, 4s `AbortController` timeout) that updates queue numbers via `textContent` and visually flags stale data when network connectivity drops."*

---

## 3. One AI-Generated Suggestion I Rejected (and Why)

> **[STUDENT TO FILL BEFORE SUBMISSION]**  
> *Example structure — replace with an actual suggestion you reviewed and changed or rejected:*  
> - **AI Suggestion:** `<Describe the specific code, schema, or design option you rejected>`  
> - **Why I Rejected It:** `<Explain the technical, security, or client-requirement reason>`  

---

## 4. One Thing I Personally Wrote or Fixed

> **[STUDENT TO FILL BEFORE SUBMISSION]**  
> *Example structure — replace with an actual bug fix, SQL/environment setup, exercise modification, or live change you implemented yourself:*  
> - **What I Wrote / Fixed:** `<Describe the file, test, deployment setup, or live change you implemented>`  
> - **How I Verified It:** `<Describe the command or live test you ran to verify it>`
