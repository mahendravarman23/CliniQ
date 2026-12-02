package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.DoctorActionResponse;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.repository.DoctorQueueRepository;
import com.clinic.queuemanagement.repository.DoctorQueueRepository.ProcedureResult;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorQueueServiceTest {

    @Mock
    private DoctorQueueRepository doctorQueueRepository;

    private DoctorQueueService doctorQueueService;
    private ClinicUserPrincipal doctor1;

    @BeforeEach
    void setUp() {
        doctorQueueService = new DoctorQueueService(doctorQueueRepository, "Asia/Kolkata");
        doctor1 = new ClinicUserPrincipal(3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1");
    }

    @Test
    void callNextReturnsCalledPatientWhenWaitingExists() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        StaffQueueItemResponse called = new StaffQueueItemResponse(
                12L, 3, today, "Surya Test", 29, "9000099999",
                1L, "Doctor 1", QueueStatus.IN_PROGRESS,
                Instant.now().minusSeconds(60), Instant.now(), null
        );

        when(doctorQueueRepository.callNext(eq(1L), eq(today), any(Instant.class)))
                .thenReturn(new ProcedureResult("CALLED", 12L, 3));
        when(doctorQueueRepository.findEntryByIdForDoctor(1L, 12L))
                .thenReturn(Optional.of(called));

        DoctorActionResponse response = doctorQueueService.callNext(doctor1);
        assertEquals("CALLED", response.getAction());
        assertEquals(3, response.getPatient().getQueueNumber());
    }

    @Test
    void callNextRefusesWhenPatientAlreadyInProgress() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        when(doctorQueueRepository.callNext(eq(1L), eq(today), any(Instant.class)))
                .thenReturn(new ProcedureResult("ALREADY_IN_PROGRESS", 12L, null));

        assertThrows(IllegalStateException.class, () -> doctorQueueService.callNext(doctor1));
    }

    @Test
    void markDoneRefusesWhenNoActivePatient() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        when(doctorQueueRepository.completeCurrent(eq(1L), eq(today), any(Instant.class)))
                .thenReturn(new ProcedureResult("NO_ACTIVE_PATIENT", null, null));

        assertThrows(IllegalStateException.class, () -> doctorQueueService.markDone(doctor1));
    }
}
