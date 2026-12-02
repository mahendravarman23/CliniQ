# REST API Reference & Manual Testing Guide

All timestamps are stored in UTC (`TIMESTAMP(3)`) and displayed in `Asia/Kolkata` (`IST`). State-changing `POST` requests require a valid session cookie (`CLINIC_SESSION`) and CSRF token (`X-XSRF-TOKEN` matching the `XSRF-TOKEN` cookie or `GET /api/auth/csrf`).

---

## 1. Endpoint Specification

| Method & URL | Role | Request Body | Response Body | Validation & Errors | DB Operations & Security |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET /api/health` | Public | — | `{status, service, timezone, clinicTime, utcTime}` | `200 OK` | No DB query |
| `GET /api/auth/csrf` | Public | — | `{token, headerName, parameterName}` | `200 OK` | Sets `XSRF-TOKEN` cookie |
| `POST /api/auth/login` | Public (CSRF req.) | `{username, password}` | `{username, role, doctorId, doctorLabel, redirectUrl}` | `@NotBlank`; `401 INVALID_CREDENTIALS`, `403` if CSRF missing | `clinic_auth` queries `v_auth_principals` + BCrypt check; role from DB |
| `POST /api/auth/logout` | Authenticated (CSRF req.) | — | `{status: "LOGGED_OUT"}` | `200 OK` | Invalidates HTTP session |
| `GET /api/auth/me` | Authenticated | — | `{username, role, doctorId, doctorLabel, redirectUrl}` | `401 UNAUTHORIZED` if not signed in | Reads `ClinicUserPrincipal` from session |
| `GET /api/front-desk/doctors` | `FRONT_DESK` | — | `[{id, displayLabel}]` | `401`/`403` for anon or `DOCTOR` | `clinic_front_desk`: `SELECT` on `doctors` |
| `POST /api/front-desk/patients` | `FRONT_DESK` (CSRF req.) | `{patientName, age, mobile, doctorId}` | `{queueEntryId, queueNumber, queueDate, doctorId, doctorLabel, status, registeredAt}` | `patientName` (2–120), `age` (0–120), `mobile` (10 digits), `doctorId` (>0); `400 VALIDATION_FAILED` | `clinic_front_desk`: `@Transactional` `INSERT IGNORE` + `FOR UPDATE` on `queue_counters`, `INSERT` `patients` & `queue_entries` |
| `GET /api/front-desk/patients/today` | `FRONT_DESK` | Optional `?doctorId=` | `[{queueEntryId, queueNumber, queueDate, patientName, age, mobile, doctorId, doctorLabel, status, registeredAt, calledAt, completedAt}]` | `401`/`403` | `clinic_front_desk`: `JOIN FETCH` for today (`Asia/Kolkata`) |
| `GET /api/doctor/queue` | `DOCTOR` | Optional `?doctorId=` (must match self) | `{doctorId, doctorLabel, queueDate, currentPatient, waitingQueue, completedToday, allToday}` | `403 FORBIDDEN` if manipulated `doctorId` != session doctor | `clinic_doctor_1`/`2`: `SELECT` on `v_doctor_1_queue` / `v_doctor_2_queue` |
| `GET /api/doctor/current` | `DOCTOR` | — | `{active, currentPatient}` | `401`/`403` | `clinic_doctor_1`/`2`: `v_doctor_N_queue` |
| `GET /api/doctor/patients/today` | `DOCTOR` | — | `[StaffQueueItemResponse]` | `401`/`403` | `clinic_doctor_1`/`2`: `v_doctor_N_queue` |
| `POST /api/doctor/call-next` | `DOCTOR` (CSRF req.) | Optional `{}` | `{action: "CALLED", message, patient}` | `409 CONFLICT` if `ALREADY_IN_PROGRESS` or `QUEUE_EMPTY`; `403` if foreign `doctorId` | `clinic_doctor_1`/`2`: `CALL sp_doctor_N_call_next(...)` |
| `POST /api/doctor/done` | `DOCTOR` (CSRF req.) | Optional `{}` | `{action: "COMPLETED", message, patient}` | `409 CONFLICT` if `NO_ACTIVE_PATIENT`; `403` if foreign ID | `clinic_doctor_1`/`2`: `CALL sp_doctor_N_done(...)` |
| `GET /api/public/display` | Public | — | `{queueDate, updatedAt, doctors: [{doctorId, doctorLabel, currentNumber, nextThreeNumbers}]}` | `200 OK`, `Cache-Control: no-store` | `clinic_public`: `SELECT` on `v_public_queue_display` (zero PII) |

---

## 2. Postman Collection

Import `docs/clinic-queue.postman_collection.json` into Postman. Update the `baseUrl` collection variable (`http://localhost:8080` locally or your HTTPS deployment URL) and supply your test passwords at runtime—no passwords are stored in the collection file.
