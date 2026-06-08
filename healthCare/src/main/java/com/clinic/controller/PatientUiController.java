//package com.clinic.controller;
//
//import com.clinic.model.Patient;
//import com.clinic.service.PatientService;
//import com.clinic.service.AppointmentService;
//import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//
//@Controller
//@RequestMapping("/patientsui")
//public class PatientUiController {
//
//    private final PatientService patientService;
//    private final AppointmentService appointmentService;
//
//    public PatientUiController(PatientService patientService, AppointmentService appointmentService) {
//        this.patientService = patientService;
//        this.appointmentService = appointmentService;
//    }
//
//    @GetMapping("/list")
//    public String displayPatientMatrix(Model model) {
//        List<Patient> patients = patientService.getAllPatients();
//        
//        // Feed View Metrics
//        long total = patients.size();
//        long active = patients.stream().filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus())).count();
//        long inactive = total - active;
//        
//        long male = patients.stream().filter(p -> "M".equalsIgnoreCase(p.getGender())).count();
//        long female = patients.stream().filter(p -> "F".equalsIgnoreCase(p.getGender())).count();
//        long other = total - (male + female);
//
//        // Bind Variables to Thymeleaf Context
//        model.addAttribute("patients", patients);
//        model.addAttribute("totalPatients", total);
//        model.addAttribute("activePatients", active);
//        model.addAttribute("inactivePatients", inactive);
//        model.addAttribute("countMale", male);
//        model.addAttribute("countFemale", female);
//        model.addAttribute("countOther", other);
//        model.addAttribute("todaysAppointmentsCount", appointmentService.getTodaysAppointments().size());
//        
//        // Object binding container for the Intake Admission Modal
//        model.addAttribute("patient", new Patient()); 
//
//        return "admin-patient";
//    }
//}