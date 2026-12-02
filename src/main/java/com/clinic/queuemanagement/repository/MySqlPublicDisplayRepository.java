package com.clinic.queuemanagement.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;

/**
 * Uses the restricted {@code clinic_public} MySQL connection pool, which only has
 * {@code SELECT} privilege on {@code v_public_queue_display} and zero access to
 * patient names, ages, mobiles, or internal patient IDs.
 */
@Repository
@ConditionalOnProperty(name = "app.db.enabled", havingValue = "true", matchIfMissing = true)
public class MySqlPublicDisplayRepository implements PublicDisplayRepository {

    private static final String SELECT_PUBLIC_VIEW_SQL = """
            SELECT doctor_id, doctor_label, queue_date, queue_number, status
            FROM v_public_queue_display
            ORDER BY doctor_id ASC, queue_number ASC
            """;

    private final JdbcTemplate publicJdbcTemplate;

    public MySqlPublicDisplayRepository(@Qualifier("publicJdbcTemplate") JdbcTemplate publicJdbcTemplate) {
        this.publicJdbcTemplate = publicJdbcTemplate;
    }

    @Override
    public List<PublicQueueRow> fetchActiveAndWaitingRows() {
        return publicJdbcTemplate.query(SELECT_PUBLIC_VIEW_SQL, (rs, rowNum) -> {
            Date queueDateSql = rs.getDate("queue_date");
            Integer queueNumber = rs.getObject("queue_number") != null ? rs.getInt("queue_number") : null;
            return new PublicQueueRow(
                    rs.getLong("doctor_id"),
                    rs.getString("doctor_label"),
                    queueDateSql != null ? queueDateSql.toLocalDate() : null,
                    queueNumber,
                    rs.getString("status")
            );
        });
    }
}
