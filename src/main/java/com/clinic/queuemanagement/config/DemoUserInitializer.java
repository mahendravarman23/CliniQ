package com.clinic.queuemanagement.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Optionally initializes the four fictional staff accounts and two doctors from
 * environment variables when {@code app.demo-seed.enabled=true}. Never stores
 * reusable passwords or hashes in source control.
 */
@Component
@ConditionalOnProperty(name = "app.db.enabled", havingValue = "true", matchIfMissing = true)
public class DemoUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

    private final JdbcTemplate migrationJdbcTemplate;
    private final TransactionTemplate migrationTx;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final boolean syncPasswords;
    private final String frontDesk1Password;
    private final String frontDesk2Password;
    private final String doctor1Password;
    private final String doctor2Password;

    public DemoUserInitializer(
            @Qualifier("migrationJdbcTemplate") JdbcTemplate migrationJdbcTemplate,
            @Qualifier("migrationTransactionManager") PlatformTransactionManager migrationTxManager,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-seed.enabled:false}") boolean seedEnabled,
            @Value("${app.demo-seed.sync-passwords:false}") boolean syncPasswords,
            @Value("${app.demo-seed.front-desk-1-password:}") String frontDesk1Password,
            @Value("${app.demo-seed.front-desk-2-password:}") String frontDesk2Password,
            @Value("${app.demo-seed.doctor-1-password:}") String doctor1Password,
            @Value("${app.demo-seed.doctor-2-password:}") String doctor2Password) {
        this.migrationJdbcTemplate = migrationJdbcTemplate;
        this.migrationTx = new TransactionTemplate(migrationTxManager);
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.syncPasswords = syncPasswords;
        this.frontDesk1Password = frontDesk1Password;
        this.frontDesk2Password = frontDesk2Password;
        this.doctor1Password = doctor1Password;
        this.doctor2Password = doctor2Password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        migrationTx.executeWithoutResult(status -> {
            seedUserIfConfigured("frontdesk1", frontDesk1Password, "FRONT_DESK");
            seedUserIfConfigured("frontdesk2", frontDesk2Password, "FRONT_DESK");

            Long doc1UserId = seedUserIfConfigured("doctor1", doctor1Password, "DOCTOR");
            if (doc1UserId != null) {
                ensureDoctorRow(1L, doc1UserId, "Doctor 1 — Dr. Priya Nair (General Medicine)");
            }

            Long doc2UserId = seedUserIfConfigured("doctor2", doctor2Password, "DOCTOR");
            if (doc2UserId != null) {
                ensureDoctorRow(2L, doc2UserId, "Doctor 2 — Dr. Karthik Raja (Pediatrics)");
            }
        });
    }

    private Long seedUserIfConfigured(String username, String rawPassword, String role) {
        List<Long> existing = migrationJdbcTemplate.query(
                "SELECT id FROM users WHERE username = ? LIMIT 1",
                (rs, rowNum) -> rs.getLong("id"),
                username
        );

        boolean hasValidPassword = StringUtils.hasText(rawPassword) && !rawPassword.startsWith("<SET_");

        if (!existing.isEmpty()) {
            Long existingId = existing.get(0);
            if (syncPasswords && hasValidPassword) {
                String updatedHash = passwordEncoder.encode(rawPassword);
                migrationJdbcTemplate.update(
                        "UPDATE users SET password_hash = ?, enabled = 1 WHERE id = ?",
                        updatedHash, existingId
                );
                log.info("Synchronized BCrypt password for demo account '{}' (local sync enabled).", username);
            }
            return existingId;
        }

        if (!hasValidPassword) {
            log.warn("Skipped seeding user '{}' because demo password env var is not configured.", username);
            return null;
        }

        String hash = passwordEncoder.encode(rawPassword);
        migrationJdbcTemplate.update(
                "INSERT INTO users (username, password_hash, role, enabled) VALUES (?, ?, ?, 1)",
                username, hash, role
        );

        Long createdId = migrationJdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ? LIMIT 1",
                Long.class,
                username
        );
        log.info("Initialized fictional demo account '{}' with role '{}'.", username, role);
        return createdId;
    }

    private void ensureDoctorRow(long doctorId, long userId, String displayLabel) {
        Integer count = migrationJdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM doctors WHERE id = ?",
                Integer.class,
                doctorId
        );
        if (count != null && count == 0) {
            migrationJdbcTemplate.update(
                    "INSERT INTO doctors (id, user_id, display_label, active) VALUES (?, ?, ?, 1)",
                    doctorId, userId, displayLabel
            );
            log.info("Initialized doctor profile id={} ('{}').", doctorId, displayLabel);
        }
    }
}
