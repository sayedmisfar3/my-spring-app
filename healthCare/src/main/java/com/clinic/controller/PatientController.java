package com.clinic.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import com.clinic.model.Patient;
import com.clinic.service.PatientService;
import jakarta.validation.Valid;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.InsuranceRepository;
import com.clinic.model.Insurance;

@Controller
@RequestMapping("/patientsui")
public class PatientController {
	
    private final PatientRepository patientRepository;
    private final PatientService patientService;
    private final InsuranceRepository insuranceRepository;

    // CONSTRUCTOR INJECTION FIX: Injecting both required architectural services cleanly
    @Autowired
    public PatientController(PatientService patientService, PatientRepository patientRepository, InsuranceRepository insuranceRepository) {
        this.patientService = patientService;
        this.patientRepository = patientRepository;
        this.insuranceRepository = insuranceRepository;
    }
     
    /**
     * Patient Master List Dashboard
     */
    @GetMapping("/list")
    public String listPatients(Model model) {
        List<Patient> patients = patientService.getAllPatients();
        model.addAttribute("patients", patients);
        // Pre-populate an empty patient object so the modal form binds fields perfectly!
        if (!model.containsAttribute("patient")) {
            model.addAttribute("patient", new Patient());
        }
        // Add insuranceList for modal dropdown
        List<Insurance> insuranceList = insuranceRepository.findAll();
        model.addAttribute("insuranceList", insuranceList);
        return "dashboard";
    }

    /**
     * Unified Patient Search Dashboard Request Route
     */
    @GetMapping("/search")
    public String searchPatients(@RequestParam(value = "searchTerm", required = false) String searchTerm, Model model) {
        List<Patient> searchResults = patientService.searchPatients(searchTerm);
        model.addAttribute("patients", searchResults);
        model.addAttribute("searchTerm", searchTerm); 
        
        if (!model.containsAttribute("patient")) {
            model.addAttribute("patient", new Patient());
        }
        return "dashboard"; 
    }

    /**
     * Display New Patient Registration Form (Standalone Page Backup)
     */
    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        if (!model.containsAttribute("patient")) {
            model.addAttribute("patient", new Patient());
        }
        List<Insurance> insuranceList = insuranceRepository.findAll();
        model.addAttribute("insuranceList", insuranceList);
        return "register-patient";
    }
    /**
     * REST endpoint to get the next available MRN for auto-filling the registration form
     */
    @GetMapping("/next-mrn")
    @ResponseBody
    public String getNextMrn() {
        return patientService.getNextMedicalRecordNumber();
    }

    /**
     * Save New Registration (Handles Dashboard Modal Submissions via POST)
     */
    @PostMapping("/register")
    public String processRegistrationForm(@Valid @ModelAttribute("patient") Patient incomingFormValues, BindingResult result, Model model) {
        // Standardize input gender codes back to database enum lookups
        incomingFormValues.setGender(normalizeGenderToFullWord(incomingFormValues.getGender()));
        if (incomingFormValues.getStatus() == null || incomingFormValues.getStatus().isEmpty()) {
            incomingFormValues.setStatus("ACTIVE");
        }
        // If insured is Yes, fetch insurance amount and name from insurance table
        if ("Yes".equalsIgnoreCase(incomingFormValues.getInsured()) && incomingFormValues.getPrimaryInsuranceId() != null) {
            Insurance insurance = insuranceRepository.findById(incomingFormValues.getPrimaryInsuranceId()).orElse(null);
            if (insurance != null) {
                incomingFormValues.setInsuranceAmount(insurance.getCoverageAmount());
                incomingFormValues.setInsuranceName(insurance.getInsurerName());
            }
        } else {
            incomingFormValues.setPrimaryInsuranceId(null);
            incomingFormValues.setInsuranceAmount(java.math.BigDecimal.ZERO);
            incomingFormValues.setInsuranceName(null);
        }
        if (result.hasErrors()) {
            // Add insuranceList for modal dropdown
            List<Insurance> insuranceList = insuranceRepository.findAll();
            model.addAttribute("insuranceList", insuranceList);
            model.addAttribute("patients", patientService.getAllPatients());
            // Keep modal open on error
            model.addAttribute("showModal", true);
            return "dashboard";
        }
        patientRepository.save(incomingFormValues);
        return "redirect:/patientsui/list";
    }
    /**
     * AJAX endpoint to fetch insurance coverage amount by insurance id
     */
    @GetMapping("/insurance/coverage/{id}")
    @ResponseBody
    public ResponseEntity<?> getInsuranceCoverage(@PathVariable("id") Long id) {
        Insurance insurance = insuranceRepository.findById(id).orElse(null);
        if (insurance == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().body(java.util.Map.of("coverageAmount", insurance.getCoverageAmount()));
    }

    /**
     * Save New Registration (Handles Standalone Page Submissions via POST)
     */
    @PostMapping("/save")
    public String savePatient(@Valid @ModelAttribute("patient") Patient patient, BindingResult result) {
        if (result.hasErrors()) {
            return "register-patient";
        }
        
        // Standardize input gender codes back to database strings here too
        patient.setGender(normalizeGenderToFullWord(patient.getGender()));
        patientService.registerPatient(patient);
        return "redirect:/patientsui/list"; 
    }

    /**
     * Detailed Summary Profile View
     */
    @GetMapping("/view/{id}")
    public String getPatientDetails(@PathVariable("id") Long id, Model model) {
        Patient patient = patientService.getPatientDetails(id);
        model.addAttribute("patient", patient);
        return "patient-details"; 
    }

    /**
     * Display Form to Edit Patient Parameters
     */
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model) {
        Patient patient = patientService.getPatientDetails(id);
        model.addAttribute("patient", patient);
        List<Insurance> insuranceList = insuranceRepository.findAll();
        model.addAttribute("insuranceList", insuranceList);
        return "edit-patient";
    }

    /**
     * Handle Submission of Updated Patient Info
     */
    @PostMapping("/update/{id}")
    public String updatePatient(@PathVariable("id") Long id, 
                                @Valid @ModelAttribute("patient") Patient patient, 
                                BindingResult result) {
        if (result.hasErrors()) {
            patient.setPatientId(id);
            return "edit-patient"; 
        }
        // Normalize gender before updating profile changes
        patient.setGender(normalizeGenderToFullWord(patient.getGender()));
        // If insured is Yes, fetch insurance amount and name from insurance table
        if ("Yes".equalsIgnoreCase(patient.getInsured()) && patient.getPrimaryInsuranceId() != null) {
            Insurance insurance = insuranceRepository.findById(patient.getPrimaryInsuranceId()).orElse(null);
            if (insurance != null) {
                patient.setInsuranceAmount(insurance.getCoverageAmount());
                patient.setInsuranceName(insurance.getInsurerName());
            }
        } else {
            patient.setPrimaryInsuranceId(null);
            patient.setInsuranceAmount(java.math.BigDecimal.ZERO);
            patient.setInsuranceName(null);
        }
        patientService.updatePatient(id, patient);
        return "redirect:/patientsui/list";
    }

    /**
     * AJAX Inline Quick Update Status Engine API
     */
    @PostMapping("/update-status")
    @ResponseBody
    public ResponseEntity<String> quickUpdateStatus(@RequestParam("id") Long id, @RequestParam("status") String status) {
        try {
            Patient patient = patientService.getPatientDetails(id);
            if (patient != null) {
                patient.setStatus(status);
                patientService.updatePatient(id, patient);
                return ResponseEntity.ok("Saved Successfully");
            }
            return ResponseEntity.status(404).body("Patient profile not found");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error processing update: " + e.getMessage());
        }
    }

    // === GENDER TRANSLATION MATRIX ENGINE ===
    private String normalizeGenderToFullWord(String formInput) {
        if (formInput == null) return "Other";
        switch (formInput.trim().toUpperCase()) {
            case "M":
            case "MALE":
                return "Male";
            case "F":
            case "FEMALE":
                return "Female";
            default:
                return "Other";
        }
    }
}