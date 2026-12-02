package com.clinic.queuemanagement.dto;

import com.clinic.queuemanagement.enums.Role;

/**
 * Authenticated user details returned to the staff browser session.
 */
public class AuthUserResponse {

    private final String username;
    private final Role role;
    private final Long doctorId;
    private final String doctorLabel;
    private final String redirectUrl;

    public AuthUserResponse(String username,
                            Role role,
                            Long doctorId,
                            String doctorLabel,
                            String redirectUrl) {
        this.username = username;
        this.role = role;
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.redirectUrl = redirectUrl;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorLabel() {
        return doctorLabel;
    }

    public String getRedirectUrl() {
        return redirectUrl;
    }
}
