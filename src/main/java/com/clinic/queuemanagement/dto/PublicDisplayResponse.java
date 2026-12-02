package com.clinic.queuemanagement.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Top-level payload returned by {@code GET /api/public/display}.
 */
public class PublicDisplayResponse {

    private final LocalDate queueDate;
    private final Instant updatedAt;
    private final List<PublicDoctorQueueDto> doctors;

    public PublicDisplayResponse(LocalDate queueDate,
                                 Instant updatedAt,
                                 List<PublicDoctorQueueDto> doctors) {
        this.queueDate = queueDate;
        this.updatedAt = updatedAt;
        this.doctors = doctors;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<PublicDoctorQueueDto> getDoctors() {
        return doctors;
    }
}
