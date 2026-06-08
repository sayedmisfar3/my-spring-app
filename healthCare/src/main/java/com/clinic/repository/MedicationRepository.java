package com.clinic.repository;

import com.clinic.model.Medication;
import com.clinic.model.MedicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MedicationRepository extends JpaRepository<Medication, Long> {
    
    // Find medications by status (ACTIVE or DISCONTINUED)
    List<Medication> findByStatus(MedicationStatus status);

    // Find medication by NDC code
    Medication findByNdcCode(String ndcCode);

    // Search by name (case-insensitive)
    List<Medication> findByNameContainingIgnoreCase(String name);
}