package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.config.SecurityConfig;
import com.clinic.queuemanagement.dto.DoctorOptionResponse;
import com.clinic.queuemanagement.dto.PatientRegistrationResponse;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import com.clinic.queuemanagement.service.RegistrationService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FrontDeskController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.db.enabled=false")
class FrontDeskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationService registrationService;

    private ClinicUserPrincipal frontDeskPrincipal() {
        return new ClinicUserPrincipal(1L, "frontdesk1", "hash", Role.FRONT_DESK, true, null, null);
    }

    private ClinicUserPrincipal doctorPrincipal() {
        return new ClinicUserPrincipal(3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1");
    }

    @Test
    void unauthenticatedRegistrationIsRejected() throws Exception {
        mockMvc.perform(post("/api/front-desk/patients")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientName\":\"Asha Test\",\"age\":28,\"mobile\":\"9000012345\",\"doctorId\":1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void doctorRoleCannotRegisterPatients() throws Exception {
        mockMvc.perform(post("/api/front-desk/patients")
                        .with(user(doctorPrincipal()))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientName\":\"Asha Test\",\"age\":28,\"mobile\":\"9000012345\",\"doctorId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRegistrationPayloadReturnsValidationErrors() throws Exception {
        mockMvc.perform(post("/api/front-desk/patients")
                        .with(user(frontDeskPrincipal()))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientName\":\"\",\"age\":-5,\"mobile\":\"123\",\"doctorId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.patientName").exists())
                .andExpect(jsonPath("$.fields.age").exists())
                .andExpect(jsonPath("$.fields.mobile").exists())
                .andExpect(jsonPath("$.fields.doctorId").exists());
    }

    @Test
    void validFrontDeskRegistrationReturns201AndGeneratedQueueNumber() throws Exception {
        Instant now = Instant.parse("2026-12-01T08:10:00Z");
        when(registrationService.registerPatient(any())).thenReturn(
                new PatientRegistrationResponse(
                        10L,
                        1,
                        LocalDate.of(2026, 12, 1),
                        1L,
                        "Doctor 1 — Dr. Priya Nair (General Medicine)",
                        QueueStatus.WAITING,
                        now
                )
        );

        mockMvc.perform(post("/api/front-desk/patients")
                        .with(user(frontDeskPrincipal()))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientName\":\"Arjun Test\",\"age\":32,\"mobile\":\"9000012345\",\"doctorId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.queueNumber").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.doctorId").value(1));
    }

    @Test
    void frontDeskCanListDoctorsAndTodaysPatients() throws Exception {
        when(registrationService.getActiveDoctors()).thenReturn(List.of(
                new DoctorOptionResponse(1L, "Doctor 1"),
                new DoctorOptionResponse(2L, "Doctor 2")
        ));
        when(registrationService.getTodaysPatients(null)).thenReturn(List.of(
                new StaffQueueItemResponse(
                        10L, 1, LocalDate.of(2026, 12, 1),
                        "Arjun Test", 32, "9000012345",
                        1L, "Doctor 1", QueueStatus.WAITING,
                        Instant.parse("2026-12-01T08:10:00Z"), null, null
                )
        ));

        mockMvc.perform(get("/api/front-desk/doctors").with(user(frontDeskPrincipal())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/front-desk/patients/today").with(user(frontDeskPrincipal())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].queueNumber").value(1))
                .andExpect(jsonPath("$[0].patientName").value("Arjun Test"));
    }
}
