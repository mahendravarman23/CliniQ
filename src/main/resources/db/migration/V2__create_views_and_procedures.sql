-- =============================================================================
-- V2: Restricted Views and Doctor-Isolated Stored Procedures
-- Executed by schema owner (clinic_mig) so SQL SECURITY DEFINER binds cleanly.
-- =============================================================================

CREATE OR REPLACE SQL SECURITY DEFINER VIEW v_auth_principals AS
SELECT u.id AS user_id,
       u.username,
       u.password_hash,
       u.role,
       u.enabled,
       d.id AS doctor_id,
       d.display_label AS doctor_label
FROM users u
LEFT JOIN doctors d ON d.user_id = u.id;

-- Public view exposes ONLY doctor labels and active/waiting queue numbers.
-- Patient names, ages, mobiles, and internal patient IDs are never included.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW v_public_queue_display AS
SELECT d.id AS doctor_id,
       d.display_label AS doctor_label,
       qe.queue_date,
       qe.queue_number,
       qe.status
FROM doctors d
LEFT JOIN queue_entries qe
       ON qe.doctor_id = d.id
      AND qe.status IN ('IN_PROGRESS', 'WAITING')
WHERE d.active = 1;

-- Doctor 1 isolated view
CREATE OR REPLACE SQL SECURITY DEFINER VIEW v_doctor_1_queue AS
SELECT qe.id AS queue_entry_id,
       qe.queue_number,
       qe.queue_date,
       qe.status,
       qe.registered_at,
       qe.called_at,
       qe.completed_at,
       p.name AS patient_name,
       p.age AS patient_age,
       p.mobile AS patient_mobile,
       d.display_label AS doctor_label
FROM queue_entries qe
JOIN patients p ON p.id = qe.patient_id
JOIN doctors d ON d.id = qe.doctor_id
WHERE qe.doctor_id = 1;

-- Doctor 2 isolated view
CREATE OR REPLACE SQL SECURITY DEFINER VIEW v_doctor_2_queue AS
SELECT qe.id AS queue_entry_id,
       qe.queue_number,
       qe.queue_date,
       qe.status,
       qe.registered_at,
       qe.called_at,
       qe.completed_at,
       p.name AS patient_name,
       p.age AS patient_age,
       p.mobile AS patient_mobile,
       d.display_label AS doctor_label
FROM queue_entries qe
JOIN patients p ON p.id = qe.patient_id
JOIN doctors d ON d.id = qe.doctor_id
WHERE qe.doctor_id = 2;

DELIMITER $$

-- Internal helper: NEVER granted to clinic_doctor_1 or clinic_doctor_2
CREATE PROCEDURE sp_doctor_call_next_internal(
    IN p_doctor_id BIGINT,
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
proc_body: BEGIN
    DECLARE v_not_found TINYINT(1) DEFAULT 0;
    DECLARE v_active_doctor_id BIGINT DEFAULT NULL;
    DECLARE v_existing_in_progress BIGINT DEFAULT NULL;
    DECLARE v_next_id BIGINT DEFAULT NULL;
    DECLARE v_next_number INT DEFAULT NULL;

    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_not_found = 1;

    SET p_queue_entry_id = NULL;
    SET p_queue_number = NULL;

    -- Lock the doctor row to serialize concurrent Call Next / Done calls for this doctor
    SET v_not_found = 0;
    SELECT id INTO v_active_doctor_id
    FROM doctors
    WHERE id = p_doctor_id AND active = 1
    LIMIT 1
    FOR UPDATE;

    IF v_not_found = 1 OR v_active_doctor_id IS NULL THEN
        SET p_result_code = 'DOCTOR_NOT_FOUND';
        LEAVE proc_body;
    END IF;

    -- Refuse if doctor already has an IN_PROGRESS patient today
    SET v_not_found = 0;
    SET v_existing_in_progress = NULL;
    SELECT id INTO v_existing_in_progress
    FROM queue_entries
    WHERE doctor_id = p_doctor_id
      AND queue_date = p_queue_date
      AND status = 'IN_PROGRESS'
    ORDER BY queue_number ASC
    LIMIT 1
    FOR UPDATE;

    IF v_not_found = 0 AND v_existing_in_progress IS NOT NULL THEN
        SET p_result_code = 'ALREADY_IN_PROGRESS';
        SET p_queue_entry_id = v_existing_in_progress;
        LEAVE proc_body;
    END IF;

    -- Lock and pick the earliest WAITING patient assigned to this doctor today
    SET v_not_found = 0;
    SET v_next_id = NULL;
    SET v_next_number = NULL;
    SELECT id, queue_number INTO v_next_id, v_next_number
    FROM queue_entries
    WHERE doctor_id = p_doctor_id
      AND queue_date = p_queue_date
      AND status = 'WAITING'
    ORDER BY queue_number ASC
    LIMIT 1
    FOR UPDATE;

    IF v_not_found = 1 OR v_next_id IS NULL THEN
        SET p_result_code = 'QUEUE_EMPTY';
        LEAVE proc_body;
    END IF;

    UPDATE queue_entries
    SET status = 'IN_PROGRESS',
        called_at = p_now
    WHERE id = v_next_id
      AND doctor_id = p_doctor_id
      AND status = 'WAITING';

    SET p_result_code = 'CALLED';
    SET p_queue_entry_id = v_next_id;
    SET p_queue_number = v_next_number;
END proc_body$$

-- Internal helper: NEVER granted to clinic_doctor_1 or clinic_doctor_2
CREATE PROCEDURE sp_doctor_done_internal(
    IN p_doctor_id BIGINT,
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
proc_body: BEGIN
    DECLARE v_not_found TINYINT(1) DEFAULT 0;
    DECLARE v_active_doctor_id BIGINT DEFAULT NULL;
    DECLARE v_current_id BIGINT DEFAULT NULL;
    DECLARE v_current_number INT DEFAULT NULL;

    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_not_found = 1;

    SET p_queue_entry_id = NULL;
    SET p_queue_number = NULL;

    -- Lock the doctor row to serialize concurrent Call Next / Done calls for this doctor
    SET v_not_found = 0;
    SELECT id INTO v_active_doctor_id
    FROM doctors
    WHERE id = p_doctor_id AND active = 1
    LIMIT 1
    FOR UPDATE;

    IF v_not_found = 1 OR v_active_doctor_id IS NULL THEN
        SET p_result_code = 'DOCTOR_NOT_FOUND';
        LEAVE proc_body;
    END IF;

    SET v_not_found = 0;
    SET v_current_id = NULL;
    SET v_current_number = NULL;
    SELECT id, queue_number INTO v_current_id, v_current_number
    FROM queue_entries
    WHERE doctor_id = p_doctor_id
      AND queue_date = p_queue_date
      AND status = 'IN_PROGRESS'
    ORDER BY queue_number ASC
    LIMIT 1
    FOR UPDATE;

    IF v_not_found = 1 OR v_current_id IS NULL THEN
        SET p_result_code = 'NO_ACTIVE_PATIENT';
        LEAVE proc_body;
    END IF;

    UPDATE queue_entries
    SET status = 'COMPLETED',
        completed_at = p_now
    WHERE id = v_current_id
      AND doctor_id = p_doctor_id
      AND status = 'IN_PROGRESS';

    SET p_result_code = 'COMPLETED';
    SET p_queue_entry_id = v_current_id;
    SET p_queue_number = v_current_number;
END proc_body$$

CREATE PROCEDURE sp_doctor_1_call_next(
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
BEGIN
    CALL sp_doctor_call_next_internal(1, p_queue_date, p_now, p_result_code, p_queue_entry_id, p_queue_number);
END$$

CREATE PROCEDURE sp_doctor_2_call_next(
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
BEGIN
    CALL sp_doctor_call_next_internal(2, p_queue_date, p_now, p_result_code, p_queue_entry_id, p_queue_number);
END$$

CREATE PROCEDURE sp_doctor_1_done(
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
BEGIN
    CALL sp_doctor_done_internal(1, p_queue_date, p_now, p_result_code, p_queue_entry_id, p_queue_number);
END$$

CREATE PROCEDURE sp_doctor_2_done(
    IN p_queue_date DATE,
    IN p_now TIMESTAMP(3),
    OUT p_result_code VARCHAR(32),
    OUT p_queue_entry_id BIGINT,
    OUT p_queue_number INT
)
SQL SECURITY DEFINER
BEGIN
    CALL sp_doctor_done_internal(2, p_queue_date, p_now, p_result_code, p_queue_entry_id, p_queue_number);
END$$

DELIMITER ;
