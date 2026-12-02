package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.PatientRegistrationResponse;
import com.clinic.queuemanagement.dto.RegisterPatientRequest;
import com.clinic.queuemanagement.entity.Doctor;
import com.clinic.queuemanagement.entity.Patient;
import com.clinic.queuemanagement.entity.QueueCounter;
import com.clinic.queuemanagement.entity.QueueEntry;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.repository.DoctorRepository;
import com.clinic.queuemanagement.repository.PatientRepository;
import com.clinic.queuemanagement.repository.QueueCounterRepository;
import com.clinic.queuemanagement.repository.QueueEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private QueueCounterRepository queueCounterRepository;

    @Mock
    private QueueEntryRepository queueEntryRepository;

    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        registrationService = new RegistrationService(
                doctorRepository,
                patientRepository,
                queueCounterRepository,
                queueEntryRepository,
                "Asia/Kolkata"
        );
    }

    @Test
    void registerPatientIncrementsCounterAndCreatesWaitingEntry() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Doctor doctor = new Doctor(3L, "Doctor 1 — Dr. Priya Nair", true);
        doctor.setId(1L);

        QueueCounter counter = new QueueCounter(today, 4);

        when(doctorRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(doctor));
        when(queueCounterRepository.findByQueueDateForUpdate(today)).thenReturn(Optional.of(counter));
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(101L);
            return p;
        });
        when(queueEntryRepository.save(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry qe = inv.getArgument(0);
            qe.setId(202L);
            return qe;
        });

        RegisterPatientRequest req = new RegisterPatientRequest("Kavya Test", 26, "9000011223", 1L);
        PatientRegistrationResponse response = registrationService.registerPatient(req);

        verify(queueCounterRepository).initializeDayIfAbsent(today);
        assertEquals(5, response.getQueueNumber());
        assertEquals(5, counter.getLastIssuedNumber());
        assertEquals(QueueStatus.WAITING, response.getStatus());
        assertEquals(today, response.getQueueDate());
        assertNotNull(response.getRegisteredAt());
    }

    @Test
    void registerPatientRejectsUnknownDoctor() {
        when(doctorRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        RegisterPatientRequest req = new RegisterPatientRequest("Kavya Test", 26, "9000011223", 99L);
        assertThrows(IllegalArgumentException.class, () -> registrationService.registerPatient(req));
    }
}
