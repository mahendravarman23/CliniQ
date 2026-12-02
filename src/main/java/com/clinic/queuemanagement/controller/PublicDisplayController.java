package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.dto.PublicDisplayResponse;
import com.clinic.queuemanagement.service.PublicDisplayService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Unauthenticated public waiting-room endpoint exposing queue numbers only.
 */
@RestController
@RequestMapping("/api/public")
public class PublicDisplayController {

    private final PublicDisplayService publicDisplayService;

    public PublicDisplayController(PublicDisplayService publicDisplayService) {
        this.publicDisplayService = publicDisplayService;
    }

    @GetMapping("/display")
    public ResponseEntity<PublicDisplayResponse> getDisplay() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(publicDisplayService.getCurrentDisplay());
    }
}
