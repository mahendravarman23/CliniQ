package com.clinic.queuemanagement.dto;

import com.clinic.queuemanagement.enums.QueueStatus;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Authenticated staff view of a patient's queue entry and lifecycle timestamps.
 * Never returned by public endpoints.
 */
public class StaffQueueItemResponse {

    private final Long queueEntryId;
    private final Integer queueNumber;
    private final LocalDate queueDate;
    private final String patientName;
    private final Integer age;
    private final String mobile;
    private final Long doctorId;
    private final String doctorLabel;
    private final QueueStatus status;
    private final Instant registeredAt;
    private final Instant calledAt;
    private final Instant completedAt;

    public StaffQueueItemResponse(Long queueEntryId,
                                  Integer queueNumber,
                                  LocalDate queueDate,
                                  String patientName,
                                  Integer age,
                                  String mobile,
                                  Long doctorId,
                                  String doctorLabel,
                                  QueueStatus status,
                                  Instant registeredAt,
                                  Instant calledAt,
                                  Instant completedAt) {
        this.queueEntryId = queueEntryId;
        this.queueNumber = queueNumber;
        this.queueDate = queueDate;
        this.patientName = patientName;
        this.age = age;
        this.mobile = mobile;
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.status = status;
        this.registeredAt = registeredAt;
        this.calledAt = calledAt;
        this.completedAt = completedAt;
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

    public String getPatientName() {
        return patientName;
    }

    public Integer getAge() {
        return age;
    }

    public String getMobile() {
        return mobile;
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

    public Instant getCalledAt() {
        return calledAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
