package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * JPA repository for patient registration records (uses {@code clinic_front_desk} pool).
 */
public interface PatientRepository extends JpaRepository<Patient, Long> {
}
