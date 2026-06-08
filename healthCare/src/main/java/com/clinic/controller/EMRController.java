package com.clinic.controller;

import com.clinic.model.CustomUserDetails;
import com.clinic.model.Encounter;
import com.clinic.model.Provider;
import com.clinic.model.Prescription;
import com.clinic.model.PrescriptionForm;
import com.clinic.model.PrescriptionItem;
import com.clinic.dto.AppointmentDashboardDto;
import com.clinic.service.EMRService;
import com.clinic.service.ClinicalNotesService; // Added for structural runtime lookup mapping
import com.clinic.repository.AppointmentRepository;
import com.clinic.repository.ProviderRepository;
import com.clinic.repository.VitalsRepository; 
import com.clinic.repository.MedicationRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/provider")
public class EMRController {

    private final AppointmentRepository appointmentRepository;
    private final ProviderRepository providerRepository;
    private final EMRService emrService;
    private final VitalsRepository vitalsRepository; 
    private final MedicationRepository medicationRepository;
    private final ClinicalNotesService notesService; // Added service dependency

    public EMRController(AppointmentRepository appointmentRepository, 
                           ProviderRepository providerRepository, 
                           EMRService emrService,
                           VitalsRepository vitalsRepository,
                           MedicationRepository medicationRepository,
                           ClinicalNotesService notesService) { // Injected constructor argument
        this.appointmentRepository = appointmentRepository;
        this.providerRepository = providerRepository;
        this.emrService = emrService;
        this.vitalsRepository = vitalsRepository;
        this.medicationRepository = medicationRepository;
        this.notesService = notesService;
    }

    @GetMapping("/desk")
    public String showProviderDesk(@RequestParam(value = "scope", defaultValue = "today") String scope,
                                   @AuthenticationPrincipal CustomUserDetails loggedInUser,
                                   Model model) {
        
        String fullName = loggedInUser.getFullName(); 
        String username = loggedInUser.getUsername(); 
        
        Provider activeProvider = null;

        if (fullName != null && !fullName.trim().isEmpty()) {
            String firstName = fullName;
            String lastName = "";
            if (fullName.contains(" ")) {
                String[] nameParts = fullName.split(" ", 2);
                firstName = nameParts[0];
                lastName = nameParts[1];
            }
            activeProvider = providerRepository.findByFirstNameAndLastName(firstName, lastName).orElse(null);
        }

        if (activeProvider == null && username != null) {
            String cleanFirstName = username.contains("_") ? username.split("_")[1] : "Indhu";
            List<Provider> matches = providerRepository.findByFirstName(cleanFirstName);
            if (!matches.isEmpty()) {
                activeProvider = matches.get(0);
            }
        }

        if (activeProvider == null) {
            return "redirect:/login?error=unresolved_provider_profile";
        }
        
        Long activeProviderId = activeProvider.getProviderId();
        String displayPhysicianName = activeProvider.getFirstName();

        LocalDateTime startDateTime;
        LocalDateTime endDateTime;

        if ("future".equalsIgnoreCase(scope)) {
            startDateTime = LocalDateTime.now();
            endDateTime = LocalDateTime.of(2099, 12, 31, 23, 59, 59);
        } else if ("past".equalsIgnoreCase(scope)) {
            startDateTime = LocalDateTime.of(1970, 1, 1, 0, 0, 0);
            endDateTime = LocalDateTime.now();
        } else { // today
            startDateTime = LocalDate.now().atStartOfDay();
            endDateTime = LocalDate.now().atTime(LocalTime.MAX);
        }

        List<AppointmentDashboardDto> filteredAppointments = appointmentRepository.findProviderDeskDashboardData(
                activeProviderId, 
                startDateTime, 
                endDateTime
        );

        model.addAttribute("appointments", filteredAppointments);
        model.addAttribute("currentScope", scope);
        model.addAttribute("providerId", activeProviderId);
        model.addAttribute("providerName", displayPhysicianName);
        
        return "provider-desk";
    }

    @GetMapping("/encounter/form")
    public String showEncounterForm(@RequestParam("appointmentId") Long appointmentId,
                                    @RequestParam("patientId") Long patientId,
                                    @AuthenticationPrincipal CustomUserDetails loggedInUser,
                                    Model model) {
        
        String username = loggedInUser.getUsername();
        String cleanFirstName = (username != null && username.contains("_")) ? username.split("_")[1] : "Indhu";
        
        Provider activeProvider = providerRepository.findByFirstName(cleanFirstName).stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No provider profile found."));
        
        Encounter encounter = new Encounter();
        encounter.setPatientId(patientId);
        encounter.setProviderId(activeProvider.getProviderId());

        model.addAttribute("encounter", encounter);
        model.addAttribute("appointmentId", appointmentId);
        model.addAttribute("availableMedications", medicationRepository.findAll());

        List<Encounter> medicalHistory = emrService.getPatientHistory(patientId);
        model.addAttribute("patientHistory", medicalHistory);

        return "provider-encounter-form"; 
    }

    @PostMapping("/encounter/save-notes")
    public String saveClinicalNotesOnly(@Valid @ModelAttribute("encounter") Encounter encounter,
                                        BindingResult result,
                                        @RequestParam("appointmentId") Long appointmentId,
                                        @AuthenticationPrincipal CustomUserDetails loggedInUser,
                                        Model model) {
        if (result.hasErrors()) {
            model.addAttribute("appointmentId", appointmentId);
            model.addAttribute("availableMedications", medicationRepository.findAll());
            model.addAttribute("patientHistory", emrService.getPatientHistory(encounter.getPatientId()));
            return "provider-encounter-form";
        }
        try {
            String username = loggedInUser.getUsername();
            String cleanFirstName = (username != null && username.contains("_")) ? username.split("_")[1] : "Indhu";
            
            Provider activeProvider = providerRepository.findByFirstName(cleanFirstName).stream().findFirst()
                    .orElseThrow(() -> new RuntimeException("No provider profile found."));
            
            encounter.setProviderId(activeProvider.getProviderId());
            emrService.createEncounter(encounter, appointmentId);
            
            return "redirect:/provider/desk?success=encounter_committed";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("appointmentId", appointmentId);
            model.addAttribute("encounterError", "Failed to save encounter: " + e.getMessage());
            model.addAttribute("availableMedications", medicationRepository.findAll());
            model.addAttribute("patientHistory", emrService.getPatientHistory(encounter.getPatientId()));
            return "provider-encounter-form";
        }
    }

    @GetMapping("/patient/vitals")
    public String showPatientVitalsProfile(@RequestParam("patientId") Long patientId,
                                           @AuthenticationPrincipal CustomUserDetails loggedInUser,
                                           Model model) {
        if (loggedInUser == null) {
            return "redirect:/login";
        }

        String username = loggedInUser.getUsername();
        String cleanFirstName = (username != null && username.contains("_")) ? username.split("_")[1] : "Indhu";
        Provider activeProvider = providerRepository.findByFirstName(cleanFirstName).stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No provider profile found."));

        List<?> realVitalsHistory = vitalsRepository.findByPatientIdOrderByVitalsIdDesc(patientId);

        model.addAttribute("patientId", patientId);
        model.addAttribute("providerName", activeProvider.getFirstName());
        model.addAttribute("vitalsHistory", realVitalsHistory); 
        model.addAttribute("isProvider", true); 

        return "vitals-history"; 
    }

    // 🌟 RECTIFIED: Automatically resolves and contextually links active tracking parameters
    @GetMapping("/prescription/form")
    public String showStandalonePrescriptionForm(@RequestParam("appointmentId") Long appointmentId,
                                                 @RequestParam("patientId") Long patientId,
                                                 @RequestParam("providerId") Long providerId,
                                                 @RequestParam("encounterId") Long encounterId,
                                                 Model model) {
        // Only allow if encounterId is present and valid
        if (encounterId == null || encounterId == 0L) {
            // Redirect back to desk with error if not valid
            return "redirect:/provider/desk?error=missing_encounter";
        }
        PrescriptionForm prescriptionForm = new PrescriptionForm();
        prescriptionForm.setAppointmentId(appointmentId);
        prescriptionForm.setPatientId(patientId);
        prescriptionForm.setProviderId(providerId);
        prescriptionForm.setEncounterId(encounterId);
        // Always provide at least one item for the form
        prescriptionForm.getItems().add(new PrescriptionItem());
        model.addAttribute("prescriptionForm", prescriptionForm);
        model.addAttribute("availableMedications", medicationRepository.findAll());
        model.addAttribute("displayPatientText", "PATIENT #" + patientId);
        model.addAttribute("displayProviderText", "PROVIDER #" + providerId);
        model.addAttribute("displayEncounterText", "ENCOUNTER #" + encounterId);
        return "prescription-form";
    }

    @PostMapping("/prescription/save")
    public String saveStandalonePrescription(@ModelAttribute("prescriptionForm") PrescriptionForm prescriptionForm) {
        try {
            emrService.savePrescriptionWithAllItems(
                prescriptionForm.getPatientId(),
                prescriptionForm.getProviderId(),
                prescriptionForm.getEncounterId(),
                prescriptionForm.getItems()
            );
            return "redirect:/provider/desk?success=prescription_saved";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/provider/desk?error=prescription_save_failed";
        }
    }

    // Handler for viewing a single EMR record by encounterId (provider desk)
    @GetMapping("/encounter/view")
    public String viewEncounterFromDesk(@RequestParam("encounterId") Long encounterId, Model model) {
        Encounter encounter = emrService.getEncounterById(encounterId);
        if (encounter == null) {
            return "redirect:/provider/desk?error=encounter_not_found";
        }
        model.addAttribute("encounter", encounter);
        return "provider-encounter-view";
    }

    // Handler for viewing a single EMR record by encounterId
    @GetMapping("/ui/emr-records/view/{encounterId}")
    public String viewEmrRecord(@PathVariable("encounterId") Long encounterId, Model model) {
        Encounter encounter = emrService.getEncounterById(encounterId);
        if (encounter == null) {
            return "error/404";
        }
        model.addAttribute("encounter", encounter);
        return "emr-record-view";
    }
}