package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.dto.DoctorActionResponse;
import com.clinic.queuemanagement.dto.DoctorCurrentResponse;
import com.clinic.queuemanagement.dto.DoctorDashboardResponse;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import com.clinic.queuemanagement.service.DoctorQueueService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST API endpoints restricted to authenticated {@code DOCTOR} staff.
 * Always resolves the doctor from the server session and explicitly refuses
 * any manipulated {@code doctorId} parameter targeting another doctor.
 */
@RestController
@RequestMapping("/api/doctor")
public class DoctorQueueController {

    private final DoctorQueueService doctorQueueService;

    public DoctorQueueController(DoctorQueueService doctorQueueService) {
        this.doctorQueueService = doctorQueueService;
    }

    @GetMapping("/queue")
    public ResponseEntity<DoctorDashboardResponse> getQueue(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId) {
        ClinicUserPrincipal principal = extractPrincipal(authentication);
        rejectCrossDoctorParameter(principal, doctorId);
        return ResponseEntity.ok(doctorQueueService.getDashboard(principal));
    }

    @GetMapping("/current")
    public ResponseEntity<DoctorCurrentResponse> getCurrent(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId) {
        ClinicUserPrincipal principal = extractPrincipal(authentication);
        rejectCrossDoctorParameter(principal, doctorId);
        return ResponseEntity.ok(doctorQueueService.getCurrentPatient(principal));
    }

    @GetMapping("/patients/today")
    public ResponseEntity<List<StaffQueueItemResponse>> getTodaysPatients(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId) {
        ClinicUserPrincipal principal = extractPrincipal(authentication);
        rejectCrossDoctorParameter(principal, doctorId);
        return ResponseEntity.ok(doctorQueueService.getTodaysPatients(principal));
    }

    @PostMapping("/call-next")
    public ResponseEntity<DoctorActionResponse> callNext(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId,
            @RequestBody(required = false) Map<String, Object> body) {
        ClinicUserPrincipal principal = extractPrincipal(authentication);
        rejectCrossDoctorParameter(principal, doctorId);
        rejectCrossDoctorBody(principal, body);
        return ResponseEntity.ok(doctorQueueService.callNext(principal));
    }

    @PostMapping("/done")
    public ResponseEntity<DoctorActionResponse> done(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId,
            @RequestBody(required = false) Map<String, Object> body) {
        ClinicUserPrincipal principal = extractPrincipal(authentication);
        rejectCrossDoctorParameter(principal, doctorId);
        rejectCrossDoctorBody(principal, body);
        return ResponseEntity.ok(doctorQueueService.markDone(principal));
    }

    private ClinicUserPrincipal extractPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof ClinicUserPrincipal principal)) {
            throw new AccessDeniedException("Authentication required");
        }
        return principal;
    }

    private void rejectCrossDoctorParameter(ClinicUserPrincipal principal, Long requestedDoctorId) {
        if (requestedDoctorId != null && !requestedDoctorId.equals(principal.getDoctorId())) {
            throw new AccessDeniedException("Doctors cannot access or modify another doctor's queue");
        }
    }

    private void rejectCrossDoctorBody(ClinicUserPrincipal principal, Map<String, Object> body) {
        if (body == null) {
            return;
        }
        Object rawDoctorId = body.get("doctorId");
        if (rawDoctorId != null) {
            try {
                long requested = Long.parseLong(rawDoctorId.toString());
                if (requested != principal.getDoctorId()) {
                    throw new AccessDeniedException("Doctors cannot access or modify another doctor's queue");
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid doctorId parameter");
            }
        }
        Object rawQueueEntryId = body.get("queueEntryId");
        if (rawQueueEntryId != null) {
            try {
                long requestedEntryId = Long.parseLong(rawQueueEntryId.toString());
                DoctorCurrentResponse current = doctorQueueService.getCurrentPatient(principal);
                boolean matchesCurrent = current.getCurrentPatient() != null
                        && Long.valueOf(requestedEntryId).equals(current.getCurrentPatient().getQueueEntryId());
                boolean inOwnQueue = doctorQueueService.getTodaysPatients(principal).stream()
                        .anyMatch(item -> Long.valueOf(requestedEntryId).equals(item.getQueueEntryId()));
                if (!matchesCurrent && !inOwnQueue) {
                    throw new AccessDeniedException("Cannot operate on a queue entry outside your own queue");
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid queueEntryId parameter");
            }
        }
    }
}
