package com.clinic.queuemanagement.dto;

/**
 * Dropdown item representing one of the clinic's doctors.
 */
public class DoctorOptionResponse {

    private final Long id;
    private final String displayLabel;

    public DoctorOptionResponse(Long id, String displayLabel) {
        this.id = id;
        this.displayLabel = displayLabel;
    }

    public Long getId() {
        return id;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
