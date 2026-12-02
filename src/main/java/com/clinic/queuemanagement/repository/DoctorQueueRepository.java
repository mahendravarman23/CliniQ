package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.dto.StaffQueueItemResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data-access gateway for doctor queue operations backed by doctor-specific
 * MySQL views and stored procedures.
 */
public interface DoctorQueueRepository {

    List<StaffQueueItemResponse> findTodayEntriesForDoctor(Long doctorId, LocalDate queueDate);

    Optional<StaffQueueItemResponse> findEntryByIdForDoctor(Long doctorId, Long queueEntryId);

    ProcedureResult callNext(Long doctorId, LocalDate queueDate, Instant now);

    ProcedureResult completeCurrent(Long doctorId, LocalDate queueDate, Instant now);

    record ProcedureResult(String resultCode, Long queueEntryId, Integer queueNumber) {
    }
}
