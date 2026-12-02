package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.config.SecurityConfig;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.db.enabled=false")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void unauthenticatedApiRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void unauthenticatedPrivatePageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/front-desk.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    void loginRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"frontdesk1\",\"password\":\"secret\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void validFrontDeskLoginReturnsRoleAndDashboardRedirect() throws Exception {
        ClinicUserPrincipal frontDesk = new ClinicUserPrincipal(
                1L,
                "frontdesk1",
                passwordEncoder.encode("fd-pass-123"),
                Role.FRONT_DESK,
                true,
                null,
                null
        );
        when(userDetailsService.loadUserByUsername("frontdesk1")).thenReturn(frontDesk);

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"frontdesk1\",\"password\":\"fd-pass-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("frontdesk1"))
                .andExpect(jsonPath("$.role").value("FRONT_DESK"))
                .andExpect(jsonPath("$.redirectUrl").value("/front-desk.html"));
    }

    @Test
    void validDoctorLoginReturnsDoctorDashboardRedirect() throws Exception {
        ClinicUserPrincipal doctor1 = new ClinicUserPrincipal(
                3L,
                "doctor1",
                passwordEncoder.encode("doc-pass-123"),
                Role.DOCTOR,
                true,
                1L,
                "Doctor 1 — Dr. Priya Nair (General Medicine)"
        );
        when(userDetailsService.loadUserByUsername("doctor1")).thenReturn(doctor1);

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"doctor1\",\"password\":\"doc-pass-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DOCTOR"))
                .andExpect(jsonPath("$.doctorId").value(1))
                .andExpect(jsonPath("$.redirectUrl").value("/doctor.html"));
    }

    @Test
    void invalidPasswordReturns401WithoutLeakingAccountExistence() throws Exception {
        when(userDetailsService.loadUserByUsername("unknown"))
                .thenThrow(new UsernameNotFoundException("Not found"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"unknown\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
    }

    @Test
    void doctorCannotAccessFrontDeskRoutes() throws Exception {
        ClinicUserPrincipal doctor1 = new ClinicUserPrincipal(
                3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1"
        );
        mockMvc.perform(get("/api/front-desk/doctors").with(user(doctor1)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    void frontDeskCannotAccessDoctorRoutes() throws Exception {
        ClinicUserPrincipal frontDesk = new ClinicUserPrincipal(
                1L, "frontdesk1", "hash", Role.FRONT_DESK, true, null, null
        );
        mockMvc.perform(get("/api/doctor/queue").with(user(frontDesk)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }
}
