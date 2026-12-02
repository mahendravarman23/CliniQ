-- =============================================================================
-- V3: Apply Least-Privilege Runtime Grants on Views and Stored Procedures
-- Contains zero passwords. Accounts must already exist from 01_create_database_and_users.sql.
-- =============================================================================

-- 1. Authentication account: read-only principal lookup view only
GRANT SELECT ON clinic_queue_db.v_auth_principals TO 'clinic_auth'@'%';

-- 2. Public display account: read-only public queue view only (NO patient PII tables)
GRANT SELECT ON clinic_queue_db.v_public_queue_display TO 'clinic_public'@'%';

-- 3. Front desk account: doctors read; patients & queue_entries read/insert; queue_counters read/insert/update
GRANT SELECT ON clinic_queue_db.doctors TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT ON clinic_queue_db.patients TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT ON clinic_queue_db.queue_entries TO 'clinic_front_desk'@'%';
GRANT SELECT, INSERT, UPDATE ON clinic_queue_db.queue_counters TO 'clinic_front_desk'@'%';

-- 4. Doctor 1 account: isolated view and stored procedures only
GRANT SELECT ON clinic_queue_db.v_doctor_1_queue TO 'clinic_doctor_1'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_1_call_next TO 'clinic_doctor_1'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_1_done TO 'clinic_doctor_1'@'%';

-- 5. Doctor 2 account: isolated view and stored procedures only
GRANT SELECT ON clinic_queue_db.v_doctor_2_queue TO 'clinic_doctor_2'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_2_call_next TO 'clinic_doctor_2'@'%';
GRANT EXECUTE ON PROCEDURE clinic_queue_db.sp_doctor_2_done TO 'clinic_doctor_2'@'%';
