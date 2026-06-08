package com.clinic.controller;

import com.clinic.model.Appointment;
import com.clinic.service.AppointmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;

import java.util.List;

@Controller
@RequestMapping("/receptionist/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.clinic.repository.ProviderRepository providerRepository;

    @GetMapping
    public String getAppointmentsDesk(
            @RequestParam(value = "scope", required = false, defaultValue = "today") String scope,
            @RequestParam(value = "searchQuery", required = false) String searchQuery,
            Model model) {
        List<Appointment> appointments = appointmentService.searchAppointments(searchQuery, scope);
        model.addAttribute("appointments", appointments);
        model.addAttribute("currentScope", scope);
        model.addAttribute("searchQuery", searchQuery);
        // Always provide a blank appointment object for the booking modal
        model.addAttribute("appointment", new Appointment());
        // Always provide a blank rescheduleForm object for the reschedule modal
        model.addAttribute("rescheduleForm", new Appointment());
        model.addAttribute("rescheduleId", null);
        model.addAttribute("providers", providerRepository.findAll());
        return "appointments-desk";
    }

    @PostMapping("/book")
    public String bookAppointment(
            @Valid @ModelAttribute Appointment appointment,
            BindingResult result,
            @RequestParam(value = "scope", defaultValue = "today") String currentScope,
            Model model,
            @RequestParam(value = "searchQuery", required = false) String searchQuery) {
        if (result.hasErrors()) {
            // Repopulate appointments for the desk view
            List<Appointment> appointments = appointmentService.searchAppointments(searchQuery, currentScope);
            model.addAttribute("appointments", appointments);
            model.addAttribute("currentScope", currentScope);
            model.addAttribute("searchQuery", searchQuery);
            model.addAttribute("org.springframework.validation.BindingResult.appointment", result);
            model.addAttribute("appointment", appointment);
            model.addAttribute("showBookingModal", true);
            model.addAttribute("providers", providerRepository.findAll());
            return "appointments-desk";
        }
        try {
            appointmentService.bookAppointment(appointment);
        } catch (com.clinic.exception.AppointmentValidationException ex) {
            List<Appointment> appointments = appointmentService.searchAppointments(searchQuery, currentScope);
            model.addAttribute("appointments", appointments);
            model.addAttribute("currentScope", currentScope);
            model.addAttribute("searchQuery", searchQuery);
            model.addAttribute("appointment", appointment);
            model.addAttribute("showBookingModal", true);
            model.addAttribute("bookingErrorMessage", ex.getMessage());
            return "appointments-desk";
        }
        return "redirect:/receptionist/appointments?scope=" + currentScope;
    }

    @PostMapping("/reschedule/{id}")
    public String rescheduleAppointment(
            @PathVariable("id") Long id,
            @ModelAttribute("rescheduleForm") Appointment updated,
            @RequestParam(value = "scope", defaultValue = "today") String currentScope,
            Model model,
            @RequestParam(value = "searchQuery", required = false) String searchQuery) {
        System.out.println("[DEBUG] Reschedule form submitted: id=" + id
            + ", appointmentDateTime=" + updated.getAppointmentDateTime()
            + ", providerId=" + updated.getProviderId()
            + ", durationMinutes=" + updated.getDurationMinutes()
            + ", visitType=" + updated.getVisitType()
            + ", patientId=" + updated.getPatientId()
            + ", appointmentId=" + updated.getAppointmentId());
        try {
            Appointment appt = appointmentService.rescheduleAppointment(id, updated);
            // Determine new scope based on updated date
            java.time.LocalDate today = java.time.LocalDate.now();
            String newScope;
            if (appt != null && appt.getAppointmentDateTime() != null) {
                java.time.LocalDate apptDate = appt.getAppointmentDateTime().toLocalDate();
                if (apptDate.isEqual(today)) {
                    newScope = "today";
                } else if (apptDate.isAfter(today)) {
                    newScope = "future";
                } else {
                    newScope = "past";
                }
            } else {
                newScope = currentScope;
            }
            return "redirect:/receptionist/appointments?scope=" + newScope;
        } catch (com.clinic.exception.AppointmentValidationException ex) {
            List<Appointment> appointments = appointmentService.searchAppointments(searchQuery, currentScope);
            model.addAttribute("appointments", appointments);
            model.addAttribute("currentScope", currentScope);
            model.addAttribute("searchQuery", searchQuery);
            model.addAttribute("rescheduleForm", updated);
            model.addAttribute("showRescheduleModal", true);
            model.addAttribute("rescheduleId", id);
            model.addAttribute("appointment", new Appointment());
            model.addAttribute("rescheduleErrorMessage", ex.getMessage());
            model.addAttribute("providers", providerRepository.findAll());
            return "appointments-desk";
        }
    }
    @PostMapping("/cancel/{id}")
    public String cancelAppointment(@PathVariable("id") Long id,
                                    @RequestParam(value = "scope", defaultValue = "today") String currentScope) {
        appointmentService.cancelAppointment(id);
        return "redirect:/receptionist/appointments?scope=" + currentScope;
    }
}
