package com.clinic.controller;

import com.clinic.service.PatientService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminPatientRosterController {
    private final PatientService patientService;

    public AdminPatientRosterController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping("/patient-roster")
    public String showPatientRoster(Model model) {
        model.addAttribute("patients", patientService.getAllPatients());
        return "admin-patient-roster";
    }
}
