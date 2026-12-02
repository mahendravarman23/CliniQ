package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.DoctorOptionResponse;
import com.clinic.queuemanagement.dto.PatientRegistrationResponse;
import com.clinic.queuemanagement.dto.RegisterPatientRequest;
import com.clinic.queuemanagement.dto.StaffQueueItemResponse;
import com.clinic.queuemanagement.entity.Doctor;
import com.clinic.queuemanagement.entity.Patient;
import com.clinic.queuemanagement.entity.QueueCounter;
import com.clinic.queuemanagement.entity.QueueEntry;
import com.clinic.queuemanagement.enums.QueueStatus;
import com.clinic.queuemanagement.repository.DoctorRepository;
import com.clinic.queuemanagement.repository.PatientRepository;
import com.clinic.queuemanagement.repository.QueueCounterRepository;
import com.clinic.queuemanagement.repository.QueueEntryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Handles Front Desk doctor lookup, atomic daily queue number generation, and
 * today's patient list queries inside transactional boundaries.
 */
@Service
public class RegistrationService {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final QueueCounterRepository queueCounterRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final ZoneId clinicZone;

    public RegistrationService(DoctorRepository doctorRepository,
                               PatientRepository patientRepository,
                               QueueCounterRepository queueCounterRepository,
                               QueueEntryRepository queueEntryRepository,
                               @Value("${clinic.timezone:Asia/Kolkata}") String timezone) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.queueCounterRepository = queueCounterRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.clinicZone = ZoneId.of(timezone);
    }

    @Transactional(readOnly = true)
    public List<DoctorOptionResponse> getActiveDoctors() {
        return doctorRepository.findByActiveTrueOrderByIdAsc()
                .stream()
                .map(doctor -> new DoctorOptionResponse(doctor.getId(), doctor.getDisplayLabel()))
                .toList();
    }

    /**
     * Registers a new patient and assigns the next clinic-wide daily queue number.
     * Both the counter update and entity inserts commit or roll back together.
     */
    @Transactional
    public PatientRegistrationResponse registerPatient(RegisterPatientRequest request) {
        Doctor doctor = doctorRepository.findByIdAndActiveTrue(request.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Selected doctor was not found or is inactive"));

        LocalDate today = LocalDate.now(clinicZone);
        Instant now = Instant.now();

        queueCounterRepository.initializeDayIfAbsent(today);
        QueueCounter counter = queueCounterRepository.findByQueueDateForUpdate(today)
                .orElseThrow(() -> new IllegalStateException("Queue counter could not be locked for " + today));

        int nextNumber = counter.getLastIssuedNumber() + 1;
        counter.setLastIssuedNumber(nextNumber);
        queueCounterRepository.save(counter);

        Patient patient = new Patient(
                request.getPatientName().trim(),
                request.getAge(),
                request.getMobile().trim(),
                now
        );
        Patient savedPatient = patientRepository.save(patient);

        QueueEntry entry = new QueueEntry(
                savedPatient,
                doctor,
                nextNumber,
                today,
                QueueStatus.WAITING,
                now
        );
        QueueEntry savedEntry = queueEntryRepository.save(entry);

        return new PatientRegistrationResponse(
                savedEntry.getId(),
                savedEntry.getQueueNumber(),
                savedEntry.getQueueDate(),
                doctor.getId(),
                doctor.getDisplayLabel(),
                savedEntry.getStatus(),
                savedEntry.getRegisteredAt()
        );
    }

    @Transactional(readOnly = true)
    public List<StaffQueueItemResponse> getTodaysPatients(Long doctorIdFilter) {
        LocalDate today = LocalDate.now(clinicZone);
        return queueEntryRepository.findTodayEntries(today, doctorIdFilter)
                .stream()
                .map(entry -> new StaffQueueItemResponse(
                        entry.getId(),
                        entry.getQueueNumber(),
                        entry.getQueueDate(),
                        entry.getPatient().getName(),
                        entry.getPatient().getAge(),
                        entry.getPatient().getMobile(),
                        entry.getDoctor().getId(),
                        entry.getDoctor().getDisplayLabel(),
                        entry.getStatus(),
                        entry.getRegisteredAt(),
                        entry.getCalledAt(),
                        entry.getCompletedAt()
                ))
                .toList();
    }
}
