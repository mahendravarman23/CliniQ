-- =============================================================================
-- Step 1: Create or Synchronize Database and Least-Privilege Accounts
-- Contains NO embedded passwords. Preserves all existing tables, views,
-- stored procedures, data, and runtime permissions.
--
-- Run as MySQL admin/root AFTER setting session password variables:
--   SET @mig_pw    = '<your-mig-password>';
--   SET @auth_pw   = '<your-auth-password>';
--   SET @public_pw = '<your-public-password>';
--   SET @fd_pw     = '<your-front-desk-password>';
--   SET @doc1_pw   = '<your-doctor-1-password>';
--   SET @doc2_pw   = '<your-doctor-2-password>';
--   SOURCE db/setup/01_create_database_and_users.sql;
-- =============================================================================

CREATE DATABASE IF NOT EXISTS clinic_queue_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Migration / schema owner account (WITH GRANT OPTION on clinic_queue_db only so Flyway V3 can apply least-privilege grants)
SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_mig'@'%' IDENTIFIED BY ", QUOTE(@mig_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_mig'@'%' IDENTIFIED BY ", QUOTE(@mig_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
GRANT ALL PRIVILEGES ON clinic_queue_db.* TO 'clinic_mig'@'%' WITH GRANT OPTION;

-- Least-privilege runtime accounts (existing table/view/procedure grants remain preserved)
SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_auth'@'%' IDENTIFIED BY ", QUOTE(@auth_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_auth'@'%' IDENTIFIED BY ", QUOTE(@auth_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_public'@'%' IDENTIFIED BY ", QUOTE(@public_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_public'@'%' IDENTIFIED BY ", QUOTE(@public_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_front_desk'@'%' IDENTIFIED BY ", QUOTE(@fd_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_front_desk'@'%' IDENTIFIED BY ", QUOTE(@fd_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_doctor_1'@'%' IDENTIFIED BY ", QUOTE(@doc1_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_doctor_1'@'%' IDENTIFIED BY ", QUOTE(@doc1_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = CONCAT("CREATE USER IF NOT EXISTS 'clinic_doctor_2'@'%' IDENTIFIED BY ", QUOTE(@doc2_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = CONCAT("ALTER USER 'clinic_doctor_2'@'%' IDENTIFIED BY ", QUOTE(@doc2_pw));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

FLUSH PRIVILEGES;
