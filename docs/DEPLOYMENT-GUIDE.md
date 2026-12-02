# Deployment Guide — CliniQ (Clinic Queue Management System)

## 1. Hosting Compatibility Check (Critical for Requirement R5)

This application enforces privacy and cross-doctor isolation inside **MySQL 8.0** using **6 separate MySQL accounts**, views (`v_public_queue_display`, `v_doctor_1_queue`, `v_doctor_2_queue`), and `SQL SECURITY DEFINER` stored procedures.

- **Important Limitation of Shared Free MySQL Hosts:** Many free shared MySQL providers (such as basic free tiers of Clever Cloud or single-user shared DB plans) give only **one** MySQL user and block `CREATE USER` / `GRANT`. Using a single shared DB user weakens R5 database-level isolation.
- **Recommended Hosting Platforms Supporting Full MySQL Grants + Docker/Java + HTTPS:**
  1. **Railway (Docker Web Service + MySQL 8.0 Service with root access):** Full control over MySQL `root` so you can run `01_create_database_and_users.sql`, persistent volume, automatic HTTPS domain.
  2. **Cloud VPS (DigitalOcean Droplet / Azure VM / AWS EC2 / Oracle Cloud Free Tier) + Docker Compose + Caddy/Nginx:** Runs `mysql:8.0` and the app `Dockerfile` behind automatic Let's Encrypt HTTPS.
  3. **Render / Fly.io (Web Service via `Dockerfile`) + Managed MySQL (Aiven / DigitalOcean Managed MySQL / AWS RDS):** Use a MySQL instance where the admin user holds `CREATE USER` and `GRANT OPTION`.

---

## 2. Step-by-Step Deployment (Railway or VPS with Docker)

### Step A: Provision MySQL 8.0 & Create Least-Privilege Accounts
1. Provision a persistent MySQL 8.0 database (`clinic_queue_db`).
2. Connect using a MySQL admin client (e.g., MySQL Workbench or `mysql` CLI over SSL) as the admin/`root` user.
3. Set strong random passwords in your session (do NOT save them in Git) and run `db/setup/01_create_database_and_users.sql`:
   ```sql
   SET @mig_pw    = '<STRONG_MIG_PW>';
   SET @auth_pw   = '<STRONG_AUTH_PW>';
   SET @public_pw = '<STRONG_PUBLIC_PW>';
   SET @fd_pw     = '<STRONG_FD_PW>';
   SET @doc1_pw   = '<STRONG_DOC1_PW>';
   SET @doc2_pw   = '<STRONG_DOC2_PW>';
   SOURCE db/setup/01_create_database_and_users.sql;
   ```
   *(If your managed host restricts `WITH GRANT OPTION` for `clinic_mig`, remove `V3__grant_runtime_privileges.sql` or execute `db/setup/02_grant_runtime_privileges.sql` as the MySQL admin immediately after Flyway completes `V1` and `V2`.)*

### Step B: Configure Environment Variables on Your App Host
Set these environment variables in your hosting dashboard (never commit them):
- `DB_HOST=<mysql-host>`
- `DB_PORT=3306`
- `DB_NAME=clinic_queue_db`
- `DB_USE_SSL=true` *(set `false` only on private local Docker networks without TLS)*
- `CLINIC_TIMEZONE=Asia/Kolkata`
- `APP_COOKIE_SECURE=true` *(requires HTTPS)*
- `DB_MIG_USER=clinic_mig` / `DB_MIG_PASSWORD=<STRONG_MIG_PW>`
- `DB_AUTH_USER=clinic_auth` / `DB_AUTH_PASSWORD=<STRONG_AUTH_PW>`
- `DB_PUBLIC_USER=clinic_public` / `DB_PUBLIC_PASSWORD=<STRONG_PUBLIC_PW>`
- `DB_FRONT_DESK_USER=clinic_front_desk` / `DB_FRONT_DESK_PASSWORD=<STRONG_FD_PW>`
- `DB_DOCTOR_1_USER=clinic_doctor_1` / `DB_DOCTOR_1_PASSWORD=<STRONG_DOC1_PW>`
- `DB_DOCTOR_2_USER=clinic_doctor_2` / `DB_DOCTOR_2_PASSWORD=<STRONG_DOC2_PW>`
- `APP_DEMO_SEED_ENABLED=true` *(for first boot; set `false` after demo users exist if desired)*
- `DEMO_FRONT_DESK_1_PASSWORD=<DEMO_PW_1>`
- `DEMO_FRONT_DESK_2_PASSWORD=<DEMO_PW_2>`
- `DEMO_DOCTOR_1_PASSWORD=<DEMO_PW_3>`
- `DEMO_DOCTOR_2_PASSWORD=<DEMO_PW_4>`

### Step C: Build & Deploy Container
Deploy the repository using the root [Dockerfile](../Dockerfile). The app binds to `${PORT}` (default `8080`) and exposes `GET /api/health` for health checks.

---

## 3. Post-Deployment Verification Checklist

1. Open `https://<your-domain>/api/health` -> verify `{"status":"UP","timezone":"Asia/Kolkata"}`.
2. Open `https://<your-domain>/display.html` on a **mobile phone** -> verify both doctor panels appear with `Live · Auto-updating`.
3. Sign in at `https://<your-domain>/login.html` as `frontdesk1`, register a synthetic patient, and confirm the queue number appears on the phone's `/display.html` within ~2 seconds without refreshing.
4. Sign in as `doctor1` in a separate browser/incognito tab, click **Call Next** and **Done**, and verify timestamps persist across page reload.

---

## 4. Troubleshooting

- **Flyway fails on `V3` (`Access denied for user 'clinic_mig'`):** Ensure `clinic_mig` was granted `WITH GRANT OPTION` on `clinic_queue_db.*`, or run `db/setup/02_grant_runtime_privileges.sql` as MySQL admin.
- **Session lost after login on HTTPS:** Verify `APP_COOKIE_SECURE=true` is set ONLY when serving over HTTPS, and `server.forward-headers-strategy=framework` is active behind your reverse proxy.
- **403 on POST requests:** Confirm browser accepts cookies (`XSRF-TOKEN` and `CLINIC_SESSION`) and same-origin requests are used.
