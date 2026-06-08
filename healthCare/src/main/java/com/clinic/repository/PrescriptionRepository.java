package com.clinic.repository;

import com.clinic.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    Optional<Prescription> findByEncounterId(Long encounterId);
    List<Prescription> findByStatus(Prescription.PrescriptionStatus status);
    List<Prescription> findByStatusAndPrescribedDateBetween(Prescription.PrescriptionStatus status, LocalDateTime start, LocalDateTime end);
    List<Prescription> findByStatusAndPrescribedDateBefore(Prescription.PrescriptionStatus status, LocalDateTime before);
    List<Prescription> findByPrescribedDateBetween(LocalDateTime start, LocalDateTime end);
    List<Prescription> findByPrescribedDateBefore(LocalDateTime before);
}