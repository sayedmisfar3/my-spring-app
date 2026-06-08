package com.clinic.controller;

import com.clinic.model.User;
import com.clinic.model.Appointment;
import com.clinic.model.Medication;
import com.clinic.model.Provider;
import com.clinic.model.MedicationStock;
import com.clinic.repository.ProviderRepository;
import com.clinic.repository.UserRepository;
import com.clinic.repository.MedicationRepository;       // Added missing import
import com.clinic.repository.MedicationStockRepository;
import com.clinic.service.DashboardAnalyticsService;
import com.clinic.service.AppointmentService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class AdminDashboardViewController {

    private final DashboardAnalyticsService analyticsService;
    private final UserRepository userRepository;
    private final ProviderRepository providerRepository; 
    private final PasswordEncoder passwordEncoder;
    private final AppointmentService appointmentService;
    private final MedicationStockRepository stockRepo;
    private final MedicationRepository medicationRepo;      // Added missing field injection

    public AdminDashboardViewController(DashboardAnalyticsService analyticsService, 
                                       UserRepository userRepository, 
                                       ProviderRepository providerRepository, 
                                       PasswordEncoder passwordEncoder,
                                       AppointmentService appointmentService,
                                       MedicationStockRepository stockRepo,
                                       MedicationRepository medicationRepo) { // Injected here
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
        this.providerRepository = providerRepository;
        this.passwordEncoder = passwordEncoder;
        this.appointmentService = appointmentService;
        this.stockRepo = stockRepo;
        this.medicationRepo = medicationRepo;
    }

    @GetMapping("/admin/dashboard")
    public String displayAdminDashboard(Model model) {
        Map<String, Object> dynamicMetrics = analyticsService.getDashboardMetrics();
        model.addAllAttributes(dynamicMetrics);
        
        try {
            List<MedicationStock> stocks = stockRepo.findAll();
            long lowStockCount = 0;
            if (stocks != null) {
                for (MedicationStock s : stocks) {
                    if (s.getMedicationId() != null && s.getQuantityOnHand() != null && s.getReorderLevel() != null 
                        && s.getQuantityOnHand().compareTo(s.getReorderLevel()) <= 0) {
                        lowStockCount++;
                    }
                }
            }
            model.addAttribute("lowStockCount", lowStockCount);
        } catch (Exception e) {
            model.addAttribute("lowStockCount", 0);
        }

        return "admin-dashboard"; 
    }

    @GetMapping("/admin/register-role")
    public String showRegistrationForm(Model model) {
        model.addAttribute("user", new User());
        return "register-role";
    }

    @PostMapping("/admin/register-role")
    public String processRoleRegistration(@ModelAttribute("user") User user, Model model) {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            model.addAttribute("error", "Username is already taken.");
            return "register-role";
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);
        return "redirect:/admin/dashboard?success=user_created";
    }

    @GetMapping("/admin/provider-emr")
    public String displayProviderEmrViewport(@RequestParam(value = "providerId", required = false) Long providerId, Model model) {
        List<Provider> physiciansList = providerRepository.findAll(); 
        model.addAttribute("providers", physiciansList);
        model.addAttribute("selectedProviderId", providerId);

        List<com.clinic.dto.AppointmentDashboardDto> pastHistory = new ArrayList<>();
        List<com.clinic.dto.AppointmentDashboardDto> todaysAppts = new ArrayList<>();
        List<com.clinic.dto.AppointmentDashboardDto> futureAppts = new ArrayList<>();

        if (providerId != null) {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDateTime startOfDay = today.atStartOfDay();
            java.time.LocalDateTime endOfDay = today.atTime(23, 59, 59);
            java.time.LocalDateTime minDate = java.time.LocalDate.of(2000, 1, 1).atStartOfDay();
            java.time.LocalDateTime maxDate = java.time.LocalDate.of(2100, 12, 31).atTime(23, 59, 59);

            // Past
            pastHistory = appointmentService.getProviderDeskDashboardData(providerId, minDate, startOfDay.minusSeconds(1));
            // Today
            todaysAppts = appointmentService.getProviderDeskDashboardData(providerId, startOfDay, endOfDay);
            // Future
            futureAppts = appointmentService.getProviderDeskDashboardData(providerId, endOfDay.plusSeconds(1), maxDate);
        }

        model.addAttribute("pastAppointments", pastHistory);
        model.addAttribute("todaysAppointments", todaysAppts);
        model.addAttribute("futureAppointments", futureAppts);

        return "admin-provider-emr";
    }

    @GetMapping("/ui/appointments")
    public String displaySchedulingDesk(
            @RequestParam(value = "searchQuery", required = false) String searchQuery, 
            @RequestParam(value = "scope", required = false, defaultValue = "today") String scope,
            Model model) {
        
        List<Appointment> masterAppointmentsList;
        
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            masterAppointmentsList = appointmentService.searchAppointments(searchQuery, scope);
            model.addAttribute("currentScope", "search");
        } else {
            switch (scope.toLowerCase()) {
                case "past":
                    masterAppointmentsList = appointmentService.getPastAppointments();
                    model.addAttribute("currentScope", "past");
                    break;
                case "future":
                    masterAppointmentsList = appointmentService.getFutureAppointments();
                    model.addAttribute("currentScope", "future");
                    break;
                case "today":
                default:
                    masterAppointmentsList = appointmentService.getTodaysAppointments();
                    model.addAttribute("currentScope", "today");
                    break;
            }
        }
        
        model.addAttribute("appointments", masterAppointmentsList);
        model.addAttribute("todaysAppointmentsCount", appointmentService.getTodaysAppointments().size());

        return "admin-appointments"; 
    }

    @GetMapping("/admin/pharmacy-summary")
    public String displayAdminPharmacySummary(Model model) {
        try {
            List<Medication> medications = medicationRepo.findAll();
            List<MedicationStock> stocks = stockRepo.findAll();
            
            Map<Long, MedicationStock> stockMap = new HashMap<>();
            if (stocks != null) {
                for (MedicationStock s : stocks) {
                    if (s.getMedicationId() != null) {
                        stockMap.put(s.getMedicationId(), s);
                    }
                }
            }

            model.addAttribute("medications", medications != null ? medications : List.of());
            model.addAttribute("stockMap", stockMap);
        } catch (Exception e) {
            model.addAttribute("pharmacyError", "Error loading stock summary: " + e.getMessage());
        }

        return "admin-pharmacy"; 
    }

    // Handler for viewing a single EMR record by encounterId (admin/desk view)
    @GetMapping("/ui/emr-records/view/{encounterId}")
    public String viewEmrRecord(@PathVariable("encounterId") Long encounterId, Model model) {
        com.clinic.model.Encounter encounter = appointmentService.getEncounterById(encounterId);
        if (encounter == null) {
            return "error/404";
        }
        model.addAttribute("encounter", encounter);
        return "emr-record-view";
    }

    // ...existing code...
}
