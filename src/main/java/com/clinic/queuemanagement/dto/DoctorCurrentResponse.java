package com.clinic.queuemanagement.dto;

/**
 * Current consultation response for {@code GET /api/doctor/current}.
 */
public class DoctorCurrentResponse {

    private final boolean active;
    private final StaffQueueItemResponse currentPatient;

    public DoctorCurrentResponse(boolean active, StaffQueueItemResponse currentPatient) {
        this.active = active;
        this.currentPatient = currentPatient;
    }

    public boolean isActive() {
        return active;
    }

    public StaffQueueItemResponse getCurrentPatient() {
        return currentPatient;
    }
}
