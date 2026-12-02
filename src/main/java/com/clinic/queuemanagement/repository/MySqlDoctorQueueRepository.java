package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.enums.QueueStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Date;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Executes doctor queue queries and stored procedures through the doctor's own
 * restricted MySQL connection pool ({@code clinic_doctor_1} or {@code clinic_doctor_2}).
 */
@Repository
@ConditionalOnProperty(name = "app.db.enabled", havingValue = "true", matchIfMissing = true)
public class MySqlDoctorQueueRepository implements DoctorQueueRepository {

    private final JdbcTemplate doctor1JdbcTemplate;
    private final JdbcTemplate doctor2JdbcTemplate;
    private final TransactionTemplate doctor1Tx;
    private final TransactionTemplate doctor2Tx;

    public MySqlDoctorQueueRepository(
            @Qualifier("doctor1JdbcTemplate") JdbcTemplate doctor1JdbcTemplate,
            @Qualifier("doctor2JdbcTemplate") JdbcTemplate doctor2JdbcTemplate,
            @Qualifier("doctor1TransactionManager") PlatformTransactionManager doctor1TxManager,
            @Qualifier("doctor2TransactionManager") PlatformTransactionManager doctor2TxManager) {
        this.doctor1JdbcTemplate = doctor1JdbcTemplate;
        this.doctor2JdbcTemplate = doctor2JdbcTemplate;
        this.doctor1Tx = new TransactionTemplate(doctor1TxManager);
        this.doctor2Tx = new TransactionTemplate(doctor2TxManager);
    }

    @Override
    public List<StaffQueueItemResponse> findTodayEntriesForDoctor(Long doctorId, LocalDate queueDate) {
        DoctorBinding binding = resolveBinding(doctorId);
        String sql = "SELECT queue_entry_id, queue_number, queue_date, status, registered_at, called_at, "
                + "completed_at, patient_name, patient_age, patient_mobile, doctor_label "
                + "FROM " + binding.viewName() + " "
                + "WHERE queue_date = ? "
                + "ORDER BY queue_number ASC";

        return binding.jdbcTemplate().query(sql, rowMapper(doctorId), Date.valueOf(queueDate));
    }

    @Override
    public Optional<StaffQueueItemResponse> findEntryByIdForDoctor(Long doctorId, Long queueEntryId) {
        DoctorBinding binding = resolveBinding(doctorId);
        String sql = "SELECT queue_entry_id, queue_number, queue_date, status, registered_at, called_at, "
                + "completed_at, patient_name, patient_age, patient_mobile, doctor_label "
                + "FROM " + binding.viewName() + " "
                + "WHERE queue_entry_id = ? "
                + "LIMIT 1";

        List<StaffQueueItemResponse> rows = binding.jdbcTemplate().query(sql, rowMapper(doctorId), queueEntryId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public ProcedureResult callNext(Long doctorId, LocalDate queueDate, Instant now) {
        DoctorBinding binding = resolveBinding(doctorId);
        return invokeProcedure(binding.jdbcTemplate(), binding.tx(), binding.callNextProc(), queueDate, now);
    }

    @Override
    public ProcedureResult completeCurrent(Long doctorId, LocalDate queueDate, Instant now) {
        DoctorBinding binding = resolveBinding(doctorId);
        return invokeProcedure(binding.jdbcTemplate(), binding.tx(), binding.doneProc(), queueDate, now);
    }

    private ProcedureResult invokeProcedure(JdbcTemplate jdbcTemplate,
                                            TransactionTemplate tx,
                                            String procedureName,
                                            LocalDate queueDate,
                                            Instant now) {
        return tx.execute(status -> {
            SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                    .withProcedureName(procedureName)
                    .withoutProcedureColumnMetaDataAccess()
                    .declareParameters(
                            new SqlParameter("p_queue_date", Types.DATE),
                            new SqlParameter("p_now", Types.TIMESTAMP),
                            new SqlOutParameter("p_result_code", Types.VARCHAR),
                            new SqlOutParameter("p_queue_entry_id", Types.BIGINT),
                            new SqlOutParameter("p_queue_number", Types.INTEGER)
                    );

            Map<String, Object> out = call.execute(
                    Date.valueOf(queueDate),
                    Timestamp.from(now)
            );

            String resultCode = (String) out.get("p_result_code");
            Number entryIdNum = (Number) out.get("p_queue_entry_id");
            Number queueNum = (Number) out.get("p_queue_number");

            return new ProcedureResult(
                    resultCode,
                    entryIdNum != null ? entryIdNum.longValue() : null,
                    queueNum != null ? queueNum.intValue() : null
            );
        });
    }

    private DoctorBinding resolveBinding(Long doctorId) {
        if (Long.valueOf(1L).equals(doctorId)) {
            return new DoctorBinding(
                    doctor1JdbcTemplate,
                    doctor1Tx,
                    "v_doctor_1_queue",
                    "sp_doctor_1_call_next",
                    "sp_doctor_1_done"
            );
        }
        if (Long.valueOf(2L).equals(doctorId)) {
            return new DoctorBinding(
                    doctor2JdbcTemplate,
                    doctor2Tx,
                    "v_doctor_2_queue",
                    "sp_doctor_2_call_next",
                    "sp_doctor_2_done"
            );
        }
        throw new IllegalArgumentException("Unsupported doctor identity");
    }

    private RowMapper<StaffQueueItemResponse> rowMapper(Long doctorId) {
        return (rs, rowNum) -> {
            Timestamp regTs = rs.getTimestamp("registered_at");
            Timestamp calledTs = rs.getTimestamp("called_at");
            Timestamp completedTs = rs.getTimestamp("completed_at");
            return new StaffQueueItemResponse(
                    rs.getLong("queue_entry_id"),
                    rs.getInt("queue_number"),
                    rs.getDate("queue_date").toLocalDate(),
                    rs.getString("patient_name"),
                    rs.getInt("patient_age"),
                    rs.getString("patient_mobile"),
                    doctorId,
                    rs.getString("doctor_label"),
                    QueueStatus.valueOf(rs.getString("status")),
                    regTs != null ? regTs.toInstant() : null,
                    calledTs != null ? calledTs.toInstant() : null,
                    completedTs != null ? completedTs.toInstant() : null
            );
        };
    }

    private record DoctorBinding(
            JdbcTemplate jdbcTemplate,
            TransactionTemplate tx,
            String viewName,
            String callNextProc,
            String doneProc) {
    }
}
