package com.clinic.queuemanagement.security;

import com.clinic.queuemanagement.enums.Role;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Loads staff credentials exclusively from the restricted {@code v_auth_principals}
 * view using the {@code clinic_auth} MySQL connection pool.
 */
@Service
@ConditionalOnProperty(name = "app.db.enabled", havingValue = "true", matchIfMissing = true)
public class ClinicUserDetailsService implements UserDetailsService {

    private static final String SELECT_PRINCIPAL_SQL = """
            SELECT user_id, username, password_hash, role, enabled, doctor_id, doctor_label
            FROM v_auth_principals
            WHERE username = ?
            LIMIT 1
            """;

    private final JdbcTemplate authJdbcTemplate;

    public ClinicUserDetailsService(@Qualifier("authJdbcTemplate") JdbcTemplate authJdbcTemplate) {
        this.authJdbcTemplate = authJdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        List<ClinicUserPrincipal> matches = authJdbcTemplate.query(
                SELECT_PRINCIPAL_SQL,
                (rs, rowNum) -> {
                    Long doctorId = rs.getObject("doctor_id") != null ? rs.getLong("doctor_id") : null;
                    return new ClinicUserPrincipal(
                            rs.getLong("user_id"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            Role.valueOf(rs.getString("role")),
                            rs.getBoolean("enabled"),
                            doctorId,
                            rs.getString("doctor_label")
                    );
                },
                username
        );

        if (matches.isEmpty()) {
            throw new UsernameNotFoundException("User not found");
        }
        return matches.get(0);
    }
}
