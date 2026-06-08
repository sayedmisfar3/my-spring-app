package com.clinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RoleDashboardsController {

    @GetMapping("/receptionist/dashboard")
    public String recepDash() { return "roles/receptionist-dash"; }

    @GetMapping("/physician/dashboard")
    public String physDash() { return "roles/physician-dash"; }

    @GetMapping("/nurse/dashboard")
    public String nurseDash() { return "roles/nurse-dash"; }

    @GetMapping("/billing/dashboard")
    public String billingDash() { return "roles/billing-dash"; }

    @GetMapping("/pharmacist/dashboard")
    public String pharmaDash() { return "roles/pharmacist-dash"; }
}