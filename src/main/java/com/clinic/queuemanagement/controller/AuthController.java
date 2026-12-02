package com.clinic.queuemanagement.controller;

import com.clinic.queuemanagement.dto.AuthUserResponse;
import com.clinic.queuemanagement.dto.LoginRequest;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles session-based staff authentication, logout, current-user inspection, and CSRF tokens.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    public AuthController(AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken csrfToken) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("token", csrfToken.getToken());
        body.put("headerName", csrfToken.getHeaderName());
        body.put("parameterName", csrfToken.getParameterName());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest loginRequest,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        try {
            UsernamePasswordAuthenticationToken token = UsernamePasswordAuthenticationToken.unauthenticated(
                    loginRequest.getUsername().trim(),
                    loginRequest.getPassword()
            );
            Authentication authentication = authenticationManager.authenticate(token);

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            ClinicUserPrincipal principal = (ClinicUserPrincipal) authentication.getPrincipal();
            return ResponseEntity.ok(toResponse(principal));
        } catch (BadCredentialsException | DisabledException ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", "INVALID_CREDENTIALS");
            error.put("message", "Invalid username or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(Authentication authentication,
                                                      HttpServletRequest request,
                                                      HttpServletResponse response) {
        logoutHandler.logout(request, response, authentication);
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", "LOGGED_OUT");
        return ResponseEntity.ok(body);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof ClinicUserPrincipal principal)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(toResponse(principal));
    }

    private AuthUserResponse toResponse(ClinicUserPrincipal principal) {
        String redirectUrl = principal.getRole() == Role.FRONT_DESK ? "/front-desk.html" : "/doctor.html";
        return new AuthUserResponse(
                principal.getUsername(),
                principal.getRole(),
                principal.getDoctorId(),
                principal.getDoctorLabel(),
                redirectUrl
        );
    }
}
