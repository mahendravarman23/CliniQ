package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.DoctorActionResponse;
import com.clinic.queuemanagement.dto.DoctorCurrentResponse;
import com.clinic.queuemanagement.dto.DoctorDashboardResponse;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.repository.DoctorQueueRepository;
import com.clinic.queuemanagement.repository.DoctorQueueRepository.ProcedureResult;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Enforces doctor-specific workflow rules and delegates database operations to the
 * authenticated doctor's isolated MySQL principal.
 */
@Service
public class DoctorQueueService {

    private final DoctorQueueRepository doctorQueueRepository;
    private final ZoneId clinicZone;

    public DoctorQueueService(DoctorQueueRepository doctorQueueRepository,
                              @Value("${clinic.timezone:Asia/Kolkata}") String timezone) {
        this.doctorQueueRepository = doctorQueueRepository;
        this.clinicZone = ZoneId.of(timezone);
    }

    public DoctorDashboardResponse getDashboard(ClinicUserPrincipal principal) {
        Long doctorId = requireDoctorId(principal);
        LocalDate today = LocalDate.now(clinicZone);
        List<StaffQueueItemResponse> allToday = doctorQueueRepository.findTodayEntriesForDoctor(doctorId, today);

        StaffQueueItemResponse current = allToday.stream()
                .filter(item -> item.getStatus() == QueueStatus.IN_PROGRESS)
                .findFirst()
                .orElse(null);

        List<StaffQueueItemResponse> waiting = allToday.stream()
                .filter(item -> item.getStatus() == QueueStatus.WAITING)
                .toList();

        List<StaffQueueItemResponse> completed = allToday.stream()
                .filter(item -> item.getStatus() == QueueStatus.COMPLETED)
                .toList();

        return new DoctorDashboardResponse(
                doctorId,
                principal.getDoctorLabel(),
                today,
                current,
                waiting,
                completed,
                allToday
        );
    }

    public DoctorCurrentResponse getCurrentPatient(ClinicUserPrincipal principal) {
        Long doctorId = requireDoctorId(principal);
        LocalDate today = LocalDate.now(clinicZone);
        StaffQueueItemResponse current = doctorQueueRepository.findTodayEntriesForDoctor(doctorId, today)
                .stream()
                .filter(item -> item.getStatus() == QueueStatus.IN_PROGRESS)
                .findFirst()
                .orElse(null);
        return new DoctorCurrentResponse(current != null, current);
    }

    public List<StaffQueueItemResponse> getTodaysPatients(ClinicUserPrincipal principal) {
        Long doctorId = requireDoctorId(principal);
        LocalDate today = LocalDate.now(clinicZone);
        return doctorQueueRepository.findTodayEntriesForDoctor(doctorId, today);
    }

    public DoctorActionResponse callNext(ClinicUserPrincipal principal) {
        Long doctorId = requireDoctorId(principal);
        LocalDate today = LocalDate.now(clinicZone);
        Instant now = Instant.now();

        ProcedureResult result = doctorQueueRepository.callNext(doctorId, today, now);
        String code = result != null ? result.resultCode() : null;

        if ("ALREADY_IN_PROGRESS".equals(code)) {
            throw new IllegalStateException("Finish your current consultation (Done) before calling the next patient");
        }
        if ("QUEUE_EMPTY".equals(code)) {
            throw new IllegalStateException("No waiting patients in your queue");
        }
        if (!"CALLED".equals(code) || result.queueEntryId() == null) {
            throw new IllegalStateException("Unable to call the next patient");
        }

        StaffQueueItemResponse called = doctorQueueRepository.findEntryByIdForDoctor(doctorId, result.queueEntryId())
                .orElseThrow(() -> new IllegalStateException("Called patient record could not be loaded"));

        return new DoctorActionResponse(
                "CALLED",
                "Now seeing Queue #" + called.getQueueNumber(),
                called
        );
    }

    public DoctorActionResponse markDone(ClinicUserPrincipal principal) {
        Long doctorId = requireDoctorId(principal);
        LocalDate today = LocalDate.now(clinicZone);
        Instant now = Instant.now();

        ProcedureResult result = doctorQueueRepository.completeCurrent(doctorId, today, now);
        String code = result != null ? result.resultCode() : null;

        if ("NO_ACTIVE_PATIENT".equals(code)) {
            throw new IllegalStateException("No patient is currently in consultation");
        }
        if (!"COMPLETED".equals(code) || result.queueEntryId() == null) {
            throw new IllegalStateException("Unable to complete the current consultation");
        }

        StaffQueueItemResponse completed = doctorQueueRepository.findEntryByIdForDoctor(doctorId, result.queueEntryId())
                .orElseThrow(() -> new IllegalStateException("Completed patient record could not be loaded"));

        return new DoctorActionResponse(
                "COMPLETED",
                "Completed Queue #" + completed.getQueueNumber(),
                completed
        );
    }

    private Long requireDoctorId(ClinicUserPrincipal principal) {
        if (principal == null || principal.getDoctorId() == null) {
            throw new AccessDeniedException("Authenticated account is not linked to a doctor profile");
        }
        return principal.getDoctorId();
    }
}
