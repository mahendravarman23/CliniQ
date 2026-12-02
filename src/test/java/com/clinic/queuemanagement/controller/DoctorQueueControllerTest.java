package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.config.SecurityConfig;
import com.clinic.queuemanagement.dto.DoctorActionResponse;
import com.clinic.queuemanagement.dto.DoctorDashboardResponse;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import com.clinic.queuemanagement.service.DoctorQueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DoctorQueueController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.db.enabled=false")
class DoctorQueueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DoctorQueueService doctorQueueService;

    private ClinicUserPrincipal doctor1() {
        return new ClinicUserPrincipal(3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1");
    }

    private ClinicUserPrincipal frontDesk() {
        return new ClinicUserPrincipal(1L, "frontdesk1", "hash", Role.FRONT_DESK, true, null, null);
    }

    @Test
    void frontDeskCannotAccessDoctorEndpoints() throws Exception {
        mockMvc.perform(post("/api/doctor/call-next").with(user(frontDesk())).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorCannotAccessAnotherDoctorsQueueViaManipulatedParamOrBody() throws Exception {
        mockMvc.perform(get("/api/doctor/queue?doctorId=2").with(user(doctor1())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(post("/api/doctor/call-next")
                        .with(user(doctor1()))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":2}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        verify(doctorQueueService, never()).callNext(any());
    }

    @Test
    void doctorCanViewOwnQueueAndCallNextAndComplete() throws Exception {
        StaffQueueItemResponse active = new StaffQueueItemResponse(
                10L, 1, LocalDate.of(2026, 12, 1),
                "Meena Test", 40, "9000012345",
                1L, "Doctor 1", QueueStatus.IN_PROGRESS,
                Instant.parse("2026-12-01T08:00:00Z"),
                Instant.parse("2026-12-01T08:05:00Z"),
                null
        );

        when(doctorQueueService.getDashboard(any())).thenReturn(
                new DoctorDashboardResponse(1L, "Doctor 1", LocalDate.of(2026, 12, 1),
                        active, List.of(), List.of(), List.of(active))
        );
        when(doctorQueueService.callNext(any())).thenReturn(
                new DoctorActionResponse("CALLED", "Now seeing Queue #1", active)
        );
        when(doctorQueueService.markDone(any())).thenReturn(
                new DoctorActionResponse("COMPLETED", "Completed Queue #1", active)
        );

        mockMvc.perform(get("/api/doctor/queue").with(user(doctor1())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doctorId").value(1))
                .andExpect(jsonPath("$.currentPatient.queueNumber").value(1));

        mockMvc.perform(post("/api/doctor/call-next").with(user(doctor1())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("CALLED"));

        mockMvc.perform(post("/api/doctor/done").with(user(doctor1())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("COMPLETED"));
    }

    @Test
    void conflictingStateTransitionReturns409Conflict() throws Exception {
        when(doctorQueueService.callNext(any()))
                .thenThrow(new IllegalStateException("No waiting patients in your queue"));

        mockMvc.perform(post("/api/doctor/call-next").with(user(doctor1())).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }
}
