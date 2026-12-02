package com.clinic.queuemanagement.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Provides a lightweight health endpoint for deployment checks and uptime verification.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final ZoneId clinicZone;

    public HealthController(@Value("${clinic.timezone:Asia/Kolkata}") String timezone) {
        this.clinicZone = ZoneId.of(timezone);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "clinic-queue-management");
        body.put("timezone", clinicZone.getId());
        body.put("clinicTime", ZonedDateTime.now(clinicZone).toString());
        body.put("utcTime", Instant.now().toString());
        return ResponseEntity.ok(body);
    }
}
