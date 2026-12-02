package com.clinic.queuemanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload submitted by the Front Desk to register a patient.
 * Intentionally excludes any queue-number field because numbers are always server-generated.
 */
public class RegisterPatientRequest {

    @NotBlank(message = "Patient name is required")
    @Size(min = 2, max = 120, message = "Patient name must be between 2 and 120 characters")
    private String patientName;

    @NotNull(message = "Age is required")
    @Min(value = 0, message = "Age must be at least 0")
    @Max(value = 120, message = "Age must not exceed 120")
    private Integer age;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be exactly 10 digits")
    private String mobile;

    @NotNull(message = "Doctor selection is required")
    @Positive(message = "Doctor selection must be valid")
    private Long doctorId;

    public RegisterPatientRequest() {
    }

    public RegisterPatientRequest(String patientName, Integer age, String mobile, Long doctorId) {
        this.patientName = patientName;
        this.age = age;
        this.mobile = mobile;
        this.doctorId = doctorId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }
}
