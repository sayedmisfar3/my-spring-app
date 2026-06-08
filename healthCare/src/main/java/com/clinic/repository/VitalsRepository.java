package com.clinic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.clinic.model.Vitals;
import java.util.List;

@Repository
public interface VitalsRepository extends JpaRepository<Vitals, Long> {
    
    // Ordered by primary identity sequence descending to bypass missing field errors
    List<Vitals> findByPatientIdOrderByVitalsIdDesc(Long patientId);
}