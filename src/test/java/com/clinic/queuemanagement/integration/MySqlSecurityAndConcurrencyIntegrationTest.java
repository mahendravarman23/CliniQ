package com.clinic.queuemanagement.integration;

import com.clinic.queuemanagement.dto.DoctorActionResponse;
import com.clinic.queuemanagement.dto.PatientRegistrationResponse;
import com.clinic.queuemanagement.dto.PublicDisplayResponse;
import com.clinic.queuemanagement.dto.RegisterPatientRequest;
import com.clinic.queuemanagement.enums.Role;
import com.clinic.queuemanagement.security.ClinicUserPrincipal;
import com.clinic.queuemanagement.service.DoctorQueueService;
import com.clinic.queuemanagement.service.PublicDisplayService;
import com.clinic.queuemanagement.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests against a real MySQL 8.0 {@code clinic_queue_db}
 * instance. Enabled when {@code CLINIC_MYSQL_IT_ENABLED=true} and MySQL env vars
 * are configured (see {@code scripts/run-mysql-tests.ps1}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "CLINIC_MYSQL_IT_ENABLED", matches = "true")
class MySqlSecurityAndConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private DoctorQueueService doctorQueueService;

    @Autowired
    private PublicDisplayService publicDisplayService;

    @Autowired
    @Qualifier("migrationJdbcTemplate")
    private JdbcTemplate migrationJdbcTemplate;

    @Autowired
    @Qualifier("publicJdbcTemplate")
    private JdbcTemplate publicJdbcTemplate;

    @Autowired
    @Qualifier("doctor1JdbcTemplate")
    private JdbcTemplate doctor1JdbcTemplate;

    @Autowired
    @Qualifier("doctor2JdbcTemplate")
    private JdbcTemplate doctor2JdbcTemplate;

    private LocalDate today;

    @BeforeEach
    void resetQueueForToday() {
        today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        migrationJdbcTemplate.update("DELETE FROM queue_entries WHERE queue_date = ?", Date.valueOf(today));
        migrationJdbcTemplate.update("DELETE FROM queue_counters WHERE queue_date = ?", Date.valueOf(today));
    }

    @Test
    void tc03ConcurrentRegistrationsOnNewDayProduceUniqueSequentialNumbers() throws Exception {
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<PatientRegistrationResponse>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                long doctorId = (idx % 2 == 0) ? 1L : 2L;
                return registrationService.registerPatient(new RegisterPatientRequest(
                        "Synthetic Patient " + idx,
                        25 + idx,
                        "900001000" + idx,
                        doctorId
                ));
            }));
        }

        ready.await();
        start.countDown();

        Set<Integer> issuedNumbers = new HashSet<>();
        for (Future<PatientRegistrationResponse> future : futures) {
            PatientRegistrationResponse resp = future.get();
            assertTrue(issuedNumbers.add(resp.getQueueNumber()), "Duplicate queue number issued!");
        }
        pool.shutdown();

        assertEquals(threads, issuedNumbers.size());
        for (int n = 1; n <= threads; n++) {
            assertTrue(issuedNumbers.contains(n), "Missing queue number " + n);
        }
    }

    @Test
    void tc04Tc05Tc09DoctorLifecycleAndConcurrentCallNextProtection() throws Exception {
        registrationService.registerPatient(new RegisterPatientRequest("Patient A", 30, "9000011111", 1L));
        registrationService.registerPatient(new RegisterPatientRequest("Patient B", 40, "9000022222", 1L));

        ClinicUserPrincipal doc1 = new ClinicUserPrincipal(3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1");

        // Simultaneous double Call Next must advance only 1 patient and refuse the second call
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<String> outcomes = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < 2; i++) {
            pool.submit(() -> {
                try {
                    ready.countDown();
                    start.await();
                    DoctorActionResponse resp = doctorQueueService.callNext(doc1);
                    outcomes.add(resp.getAction());
                } catch (IllegalStateException ex) {
                    outcomes.add("CONFLICT");
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        ready.await();
        start.countDown();
        pool.shutdown();
        while (!pool.isTerminated()) {
            Thread.sleep(25);
        }

        assertEquals(1, outcomes.stream().filter("CALLED"::equals).count());
        assertEquals(1, outcomes.stream().filter("CONFLICT"::equals).count());

        DoctorActionResponse done = doctorQueueService.markDone(doc1);
        assertEquals("COMPLETED", done.getAction());
        assertThrows(IllegalStateException.class, () -> doctorQueueService.markDone(doc1));
    }

    @Test
    void tc07Tc08DatabaseLevelPermissionsBlockPublicAndCrossDoctorQueries() throws Exception {
        registrationService.registerPatient(new RegisterPatientRequest("Private Name", 35, "9000033333", 2L));

        // 1. Public MySQL account must be denied access to raw tables
        assertThrows(DataAccessException.class,
                () -> publicJdbcTemplate.queryForList("SELECT name, mobile FROM patients"));
        assertThrows(DataAccessException.class,
                () -> publicJdbcTemplate.queryForList("SELECT username, password_hash FROM users"));
        assertThrows(DataAccessException.class,
                () -> publicJdbcTemplate.queryForList("SELECT patient_id FROM queue_entries"));

        // Public display service succeeds via v_public_queue_display and hides personal fields
        PublicDisplayResponse display = publicDisplayService.getCurrentDisplay();
        assertEquals(2, display.getDoctors().size());

        // 2. Doctor 1 MySQL account cannot read raw patients, queue_entries, Doctor 2 view, or Doctor 2 SP
        assertThrows(DataAccessException.class,
                () -> doctor1JdbcTemplate.queryForList("SELECT * FROM patients"));
        assertThrows(DataAccessException.class,
                () -> doctor1JdbcTemplate.queryForList("SELECT * FROM queue_entries"));
        assertThrows(DataAccessException.class,
                () -> doctor1JdbcTemplate.queryForList("SELECT * FROM v_doctor_2_queue"));
        assertThrows(DataAccessException.class,
                () -> doctor1JdbcTemplate.update("CALL sp_doctor_2_call_next(?, ?, @c, @id, @n)",
                        Date.valueOf(today), Timestamp.from(Instant.now())));

        // 3. Doctor 2 MySQL account cannot read Doctor 1 view
        assertThrows(DataAccessException.class,
                () -> doctor2JdbcTemplate.queryForList("SELECT * FROM v_doctor_1_queue"));

        // 4. Doctor 1 API blocks manipulated doctorId=2 parameter
        ClinicUserPrincipal doc1 = new ClinicUserPrincipal(3L, "doctor1", "hash", Role.DOCTOR, true, 1L, "Doctor 1");
        mockMvc.perform(get("/api/doctor/queue?doctorId=2").with(user(doc1)))
                .andExpect(status().isForbidden());
    }
}
