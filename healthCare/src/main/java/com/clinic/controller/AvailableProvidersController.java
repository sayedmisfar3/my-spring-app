package com.clinic.controller;

import com.clinic.model.Provider;
import com.clinic.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/available-providers")
public class AvailableProvidersController {
    @Autowired
    private AppointmentService appointmentService;

    @GetMapping
    public List<Provider> getAvailableProviders(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam("duration") int duration,
            @RequestParam(value = "excludeAppointmentId", required = false) Long excludeAppointmentId
    ) {
        return appointmentService.getAvailableProviders(start, duration, excludeAppointmentId);
    }
}