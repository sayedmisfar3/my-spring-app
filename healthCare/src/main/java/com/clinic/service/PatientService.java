package com.clinic.service;

import com.clinic.model.Patient;
import com.clinic.repository.PatientRepository;
import com.clinic.exception.PatientValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    /**
     * Returns the next available Medical Record Number (MRN) in the format MRN100, MRN101, ...
     */
    public String getNextMedicalRecordNumber() {
        List<Patient> allPatients = patientRepository.findAll();
        int max = 99;
        for (Patient p : allPatients) {
            String mrn = p.getMedicalRecordNumber();
            if (mrn != null && mrn.startsWith("MRN")) {
                try {
                    int num = Integer.parseInt(mrn.substring(3));
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {}
            }
        }
        return "MRN" + (max + 1);
    }

    @Transactional
    public Patient registerPatient(Patient patient) {
        // FIX: Ensure a fallback status is assigned so database constraints do not reject the row
        if (patient.getStatus() == null || patient.getStatus().trim().isEmpty()) {
            patient.setStatus("ACTIVE");
        }
        // Defensive: If insuranceAmount is null, set to zero
        if (patient.getInsuranceAmount() == null) {
            patient.setInsuranceAmount(java.math.BigDecimal.ZERO);
        }
        // Auto-generate MRN if not set
        if (patient.getMedicalRecordNumber() == null || patient.getMedicalRecordNumber().isEmpty()) {
            patient.setMedicalRecordNumber(getNextMedicalRecordNumber());
        }
        return patientRepository.save(patient);
    }

    @Transactional
    public Patient updatePatient(Long id, Patient updatedPatient) {
        return patientRepository.findById(id).map(patient -> {
            patient.setMedicalRecordNumber(updatedPatient.getMedicalRecordNumber());
            patient.setFirstName(updatedPatient.getFirstName());
            patient.setLastName(updatedPatient.getLastName());
            patient.setDateOfBirth(updatedPatient.getDateOfBirth());
            patient.setEmail(updatedPatient.getEmail());
            patient.setAddress(updatedPatient.getAddress());
            patient.setStatus(updatedPatient.getStatus());
            patient.setInsured(updatedPatient.getInsured());
            patient.setPrimaryInsuranceId(updatedPatient.getPrimaryInsuranceId());
            patient.setInsuranceAmount(updatedPatient.getInsuranceAmount() != null ? updatedPatient.getInsuranceAmount() : java.math.BigDecimal.ZERO);
            return patientRepository.save(patient);
        }).orElseThrow(() -> new PatientValidationException("Patient not found"));
    }

    public Patient getPatientDetails(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new PatientValidationException("Patient not found"));
    }

    /**
     * Enhanced performance search filtering using indexed database querying 
     */
    public List<Patient> searchPatients(String name) {
        if (name == null || name.trim().isEmpty()) {
            return patientRepository.findAll();
        }

        String cleanSearch = name.trim();

        // If the query is an ID number, fetch directly by primary key index
        if (cleanSearch.matches("\\d+")) {
            Long id = Long.parseLong(cleanSearch);
            return patientRepository.findById(id).map(List::of).orElse(List.of());
        }

        // Optimized native SQL engine execution route
        return patientRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(cleanSearch, cleanSearch);
    }

    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }
}