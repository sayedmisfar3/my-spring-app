package com.clinic.repository;

import com.clinic.model.Encounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EncounterRepository extends JpaRepository<Encounter, Long> {

    List<Encounter> findByPatientId(Long patientId);

    List<Encounter> findByAppointmentId(Long appointmentId);

 // Groups visits by diagnosis parameters to populate the department doughnut metrics
    @Query("SELECT e.diagnosis, COUNT(e) FROM Encounter e GROUP BY e.diagnosis")
    List<Object[]> getDepartmentDistribution();
    
 // Declaring this fixes the compilation error in EMRService
    List<Encounter> findByPatientIdOrderByEncounterDateDesc(Long patientId);
}
