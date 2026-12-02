package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.dto.DoctorOptionResponse;
import com.clinic.queuemanagement.dto.PatientRegistrationResponse;
import com.clinic.queuemanagement.dto.RegisterPatientRequest;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API endpoints restricted to authenticated {@code FRONT_DESK} staff.
 */
@RestController
@RequestMapping("/api/front-desk")
public class FrontDeskController {

    private final RegistrationService registrationService;

    public FrontDeskController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/doctors")
    public ResponseEntity<List<DoctorOptionResponse>> getDoctors() {
        return ResponseEntity.ok(registrationService.getActiveDoctors());
    }

    @PostMapping("/patients")
    public ResponseEntity<PatientRegistrationResponse> registerPatient(
            @Valid @RequestBody RegisterPatientRequest request) {
        PatientRegistrationResponse created = registrationService.registerPatient(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/patients/today")
    public ResponseEntity<List<StaffQueueItemResponse>> getTodaysPatients(
            @RequestParam(required = false) Long doctorId) {
        return ResponseEntity.ok(registrationService.getTodaysPatients(doctorId));
    }
}
