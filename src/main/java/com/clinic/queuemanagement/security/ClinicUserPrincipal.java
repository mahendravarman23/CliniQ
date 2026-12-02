package com.clinic.queuemanagement.security;

import com.clinic.queuemanagement.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Authenticated staff principal stored in the server-side HTTP session.
 */
public class ClinicUserPrincipal implements UserDetails {

    private final Long userId;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final boolean enabled;
    private final Long doctorId;
    private final String doctorLabel;
    private final List<GrantedAuthority> authorities;

    public ClinicUserPrincipal(Long userId,
                               String username,
                               String passwordHash,
                               Role role,
                               boolean enabled,
                               Long doctorId,
                               String doctorLabel) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    public Long getUserId() {
        return userId;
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

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
