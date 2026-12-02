package com.clinic.queuemanagement.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoUserInitializerTest {

    @Mock
    private JdbcTemplate migrationJdbcTemplate;

    @Mock
    private PlatformTransactionManager migrationTxManager;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    @SuppressWarnings("unchecked")
    void existingDemoUsersArePreservedWhenSyncPasswordsIsFalse() {
        when(migrationTxManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(migrationJdbcTemplate.query(contains("FROM users WHERE username"), any(RowMapper.class), anyString()))
                .thenReturn(List.of(1L), List.of(2L), List.of(3L), List.of(4L));
        when(migrationJdbcTemplate.queryForObject(contains("FROM doctors WHERE id"), eq(Integer.class), any()))
                .thenReturn(1);

        DemoUserInitializer initializer = new DemoUserInitializer(
                migrationJdbcTemplate, migrationTxManager, passwordEncoder,
                true, false,
                "newFd1Pass", "newFd2Pass", "newDoc1Pass", "newDoc2Pass"
        );
        initializer.run(new DefaultApplicationArguments());

        verify(migrationJdbcTemplate, never()).update(contains("UPDATE users SET password_hash"), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void existingDemoUsersGetBcryptPasswordUpdatedWhenSyncPasswordsIsTrue() {
        when(migrationTxManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(migrationJdbcTemplate.query(contains("FROM users WHERE username"), any(RowMapper.class), anyString()))
                .thenReturn(List.of(1L), List.of(2L), List.of(3L), List.of(4L));
        when(migrationJdbcTemplate.queryForObject(contains("FROM doctors WHERE id"), eq(Integer.class), any()))
                .thenReturn(1);

        DemoUserInitializer initializer = new DemoUserInitializer(
                migrationJdbcTemplate, migrationTxManager, passwordEncoder,
                true, true,
                "newFd1Pass", "newFd2Pass", "newDoc1Pass", "newDoc2Pass"
        );
        initializer.run(new DefaultApplicationArguments());

        verify(migrationJdbcTemplate, times(4))
                .update(contains("UPDATE users SET password_hash = ?, enabled = 1 WHERE id = ?"), anyString(), any());
    }
}
