package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.PublicDisplayResponse;
import com.clinic.queuemanagement.dto.PublicDoctorQueueDto;
import com.clinic.queuemanagement.repository.PublicDisplayRepository;
import com.clinic.queuemanagement.repository.PublicDisplayRepository.PublicQueueRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicDisplayServiceTest {

    @Mock
    private PublicDisplayRepository publicDisplayRepository;

    private PublicDisplayService publicDisplayService;

    @BeforeEach
    void setUp() {
        publicDisplayService = new PublicDisplayService(publicDisplayRepository, "Asia/Kolkata");
    }

    @Test
    void capsNextWaitingAtThreeAndHandlesEmptyAndPartialQueues() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        LocalDate yesterday = today.minusDays(1);

        when(publicDisplayRepository.fetchActiveAndWaitingRows()).thenReturn(List.of(
                new PublicQueueRow(1L, "Doctor 1", yesterday, 99, "WAITING"),
                new PublicQueueRow(1L, "Doctor 1", today, 2, "IN_PROGRESS"),
                new PublicQueueRow(1L, "Doctor 1", today, 3, "WAITING"),
                new PublicQueueRow(1L, "Doctor 1", today, 5, "WAITING"),
                new PublicQueueRow(1L, "Doctor 1", today, 6, "WAITING"),
                new PublicQueueRow(1L, "Doctor 1", today, 8, "WAITING"),
                new PublicQueueRow(2L, "Doctor 2", null, null, null)
        ));

        PublicDisplayResponse response = publicDisplayService.getCurrentDisplay();
        assertEquals(2, response.getDoctors().size());

        PublicDoctorQueueDto doc1 = response.getDoctors().get(0);
        assertEquals(2, doc1.getCurrentNumber());
        assertEquals(List.of(3, 5, 6), doc1.getNextThreeNumbers());

        PublicDoctorQueueDto doc2 = response.getDoctors().get(1);
        assertNull(doc2.getCurrentNumber());
        assertTrue(doc2.getNextThreeNumbers().isEmpty());
    }
}
