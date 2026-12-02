package com.clinic.queuemanagement.repository;

import com.clinic.queuemanagement.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for active clinic doctors (uses {@code clinic_front_desk} pool).
 */
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findByActiveTrueOrderByIdAsc();

    Optional<Doctor> findByIdAndActiveTrue(Long id);
}
