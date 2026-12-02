package com.clinic.queuemanagement.dto;

/**
 * Result returned after a doctor executes Call Next or Done.
 */
public class DoctorActionResponse {

    private final String action;
    private final String message;
    private final StaffQueueItemResponse patient;

    public DoctorActionResponse(String action, String message, StaffQueueItemResponse patient) {
        this.action = action;
        this.message = message;
        this.patient = patient;
    }

    public String getAction() {
        return action;
    }

    public String getMessage() {
        return message;
    }

    public StaffQueueItemResponse getPatient() {
        return patient;
    }
}
