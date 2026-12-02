package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.config.SecurityConfig;
import com.clinic.queuemanagement.dto.PublicDisplayResponse;
import com.clinic.queuemanagement.dto.PublicDoctorQueueDto;
import com.clinic.queuemanagement.service.PublicDisplayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicDisplayController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.db.enabled=false")
class PublicDisplayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublicDisplayService publicDisplayService;

    @Test
    void publicDisplayIsAccessibleAnonymouslyAndContainsNoPersonalInformation() throws Exception {
        when(publicDisplayService.getCurrentDisplay()).thenReturn(
                new PublicDisplayResponse(
                        LocalDate.of(2026, 12, 1),
                        Instant.parse("2026-12-01T08:20:00Z"),
                        List.of(
                                new PublicDoctorQueueDto(1L, "Doctor 1", 4, List.of(5, 7, 8)),
                                new PublicDoctorQueueDto(2L, "Doctor 2", null, List.of(6))
                        )
                )
        );

        MvcResult result = mockMvc.perform(get("/api/public/display"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.doctors.length()").value(2))
                .andExpect(jsonPath("$.doctors[0].currentNumber").value(4))
                .andExpect(jsonPath("$.doctors[0].nextThreeNumbers[0]").value(5))
                .andExpect(jsonPath("$.doctors[1].currentNumber").doesNotExist())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("patientName"));
        assertFalse(body.contains("mobile"));
        assertFalse(body.contains("age"));
        assertFalse(body.contains("patientId"));
        assertFalse(body.contains("queueEntryId"));
    }
}
