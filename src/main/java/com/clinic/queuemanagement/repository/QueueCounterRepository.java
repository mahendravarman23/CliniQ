package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.entity.QueueCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Manages daily clinic-wide sequence rows with InnoDB pessimistic row locking.
 */
public interface QueueCounterRepository extends JpaRepository<QueueCounter, LocalDate> {

    /**
     * Safely ensures a counter row exists for {@code queueDate} even when two requests
     * attempt the first registration of a new clinic day at the exact same instant.
     */
    @Modifying
    @Query(
            value = "INSERT IGNORE INTO queue_counters (queue_date, last_issued_number) VALUES (:queueDate, 0)",
            nativeQuery = true
    )
    void initializeDayIfAbsent(@Param("queueDate") LocalDate queueDate);

    /**
     * Acquires an exclusive row lock ({@code SELECT ... FOR UPDATE}) on today's counter.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT qc FROM QueueCounter qc WHERE qc.queueDate = :queueDate")
    Optional<QueueCounter> findByQueueDateForUpdate(@Param("queueDate") LocalDate queueDate);
}
