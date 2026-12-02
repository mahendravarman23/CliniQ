package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.entity.QueueEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * JPA repository for Front Desk queue registrations and today's patient table.
 */
public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {

    @Query("""
            SELECT qe
            FROM QueueEntry qe
            JOIN FETCH qe.patient p
            JOIN FETCH qe.doctor d
            WHERE qe.queueDate = :queueDate
              AND (:doctorId IS NULL OR d.id = :doctorId)
            ORDER BY qe.queueNumber ASC
            """)
    List<QueueEntry> findTodayEntries(
            @Param("queueDate") LocalDate queueDate,
            @Param("doctorId") Long doctorId
    );
}
