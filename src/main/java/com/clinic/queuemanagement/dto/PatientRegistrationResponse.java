package com.clinic.queuemanagement.dto;

import com.clinic.queuemanagement.enums.QueueStatus;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Confirmation payload returned after registering a patient and issuing a queue number.
 */
public class PatientRegistrationResponse {

    private final Long queueEntryId;
    private final Integer queueNumber;
    private final LocalDate queueDate;
    private final Long doctorId;
    private final String doctorLabel;
    private final QueueStatus status;
    private final Instant registeredAt;

    public PatientRegistrationResponse(Long queueEntryId,
                                       Integer queueNumber,
                                       LocalDate queueDate,
                                       Long doctorId,
                                       String doctorLabel,
                                       QueueStatus status,
                                       Instant registeredAt) {
        this.queueEntryId = queueEntryId;
        this.queueNumber = queueNumber;
        this.queueDate = queueDate;
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.status = status;
        this.registeredAt = registeredAt;
    }

    public Long getQueueEntryId() {
        return queueEntryId;
    }

    public Integer getQueueNumber() {
        return queueNumber;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorLabel() {
        return doctorLabel;
    }

    public QueueStatus getStatus() {
        return status;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
