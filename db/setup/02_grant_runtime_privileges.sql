-- =============================================================================
-- Step 2: Grant Least-Privilege Runtime Permissions
-- Run this script AFTER Flyway migrations (V1 and V2) have created tables,
-- views, and stored procedures in clinic_queue_db.
-- =============================================================================

USE clinic_queue_db;

-- Reset any existing privileges on runtime accounts cleanly
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'clinic_auth'@'%';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'clinic_public'@'%';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'clinic_front_desk'@'%';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'clinic_doctor_1'@'%';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'clinic_doctor_2'@'%';

-- 1. Authentication account: read-only access to principal lookup view only
GRANT SELECT ON clinic_queue_db.v_auth_principals TO 'clinic_auth'@'%';

-- 2. Public display account: read-only access to public queue view only (NO patient PII tables)
GRANT SELECT ON clinic_queue_db.v_public_queue_display TO 'clinic_public'@'%';

-- 3. Front desk account: read doctors; read/insert patients & queue_entries; read/insert/update queue_counters
--    Zero access to users table (password hashes never readable by front desk pool)
GRANT SELECT ON clinic_queue_db.doctors TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT ON clinic_queue_db.patients TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT ON clinic_queue_db.queue_entries TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT, UPDATE ON clinic_queue_db.queue_counters TO 'clinic_front_desk'@'%';

-- 4. Doctor 1 account: isolated to Doctor 1 view and Doctor 1 stored procedures only
GRANT SELECT ON clinic_queue_db.v_doctor_1_queue TO 'clinic_doctor_1'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_1_call_next TO 'clinic_doctor_1'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_1_done TO 'clinic_doctor_1'@'%';

-- 5. Doctor 2 account: isolated to Doctor 2 view and Doctor 2 stored procedures only
GRANT SELECT ON clinic_queue_db.v_doctor_2_queue TO 'clinic_doctor_2'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_2_call_next TO 'clinic_doctor_2'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_2_done TO 'clinic_doctor_2'@'%';

FLUSH PRIVILEGES;
