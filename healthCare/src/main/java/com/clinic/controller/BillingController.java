package com.clinic.controller;

import com.clinic.model.Invoice;
import com.clinic.model.Charge;
import com.clinic.model.Encounter;
import com.clinic.repository.ChargeRepository;
import com.clinic.repository.EncounterRepository;
import com.clinic.service.BillingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class BillingController {

    @Autowired 
    private BillingService billingService;

    @Autowired
    private ChargeRepository chargeRepository;

    @Autowired
    private EncounterRepository encounterRepository;

    // The primary dashboard view mapping
    @PreAuthorize("hasRole('ROLE_BILLING_CLERK')")
    @GetMapping("/billing")
    public String showBillingDashboard(Model model) {
        List<Invoice> activeInvoices = billingService.getAllInvoices(); 
        model.addAttribute("invoices", activeInvoices);
        return "billing"; 
    }

    // Capture fallback navigation alias
    @GetMapping("/ui/billing")
    public String renderBillingDesk(Model model) {
        List<Invoice> activeInvoices = billingService.getAllInvoices();
        model.addAttribute("invoices", activeInvoices); 
        return "billing"; 
    }

    @PostMapping("/ui/billing/charge") 
    public String addItemizedCharge(@RequestParam Long encounterId, 
                                    @RequestParam String code,
                                    @RequestParam String description, 
                                    @RequestParam BigDecimal amount) {
        // Records the entry item to the database ONLY. Does not generate an invoice automatically.
        billingService.createCharge(encounterId, code, description, amount);
        return "redirect:/ui/billing"; // Redirects smoothly back to your active UI viewport
    }

    @PostMapping("/ui/billing/invoice/generate")
    public String generateInvoice(@RequestParam Long encounterId, @RequestParam Long patientId) {
        try {
            Invoice invoice = billingService.generateInvoice(encounterId, patientId);
            // Stay on billing page after invoice creation
            return "redirect:/ui/billing";
        } catch (IllegalStateException e) {
            if ("NO_CHARGES_FOUND".equals(e.getMessage())) {
                return "redirect:/ui/patient/dashboard";
            }
            // Log and redirect to billing desk on unexpected error
            e.printStackTrace();
            return "redirect:/ui/billing?error=invoice_failed";
        } catch (Exception ex) {
            ex.printStackTrace();
            return "redirect:/ui/billing?error=invoice_failed";
        }
    }

    @PostMapping("/ui/billing/payment") 
    public String postPaymentAmount(@RequestParam Long invoiceId, @RequestParam BigDecimal amount) {
        billingService.recordPayment(invoiceId, amount);
        return "redirect:/ui/billing";
    }

    @PostMapping("/ui/billing/claim/submit") 
    public String sendInsuranceClaim(@RequestParam Long invoiceId, @RequestParam String insurerName,
                                     org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            billingService.submitClaim(invoiceId, insurerName);
            redirectAttributes.addFlashAttribute("successMessage", "Insurance claim submitted successfully. Invoice marked as PAID.");
        } catch (RuntimeException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("INSUFFICIENT_COVERAGE:")) {
                String errorMsg = e.getMessage().substring("INSUFFICIENT_COVERAGE:".length());
                redirectAttributes.addFlashAttribute("errorMessage", errorMsg);
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Claim submission failed: " + e.getMessage());
            }
        }
        return "redirect:/ui/billing";
    }

    @GetMapping("/ui/billing/charges/encounter/{encounterId}")
    @ResponseBody
    public ResponseEntity<List<Charge>> getUnbilledChargesByEncounter(@PathVariable Long encounterId) {
        List<Charge> charges = chargeRepository.findByEncounterId(encounterId);
        return ResponseEntity.ok(charges);
    }

    /**
     * REST endpoint for billing preview: returns all charges, patient, and insurance info for the encounter.
     */
    @GetMapping("/api/billing/setup-preview/{encounterId}")
    @ResponseBody
    public ResponseEntity<?> getBillingPreview(@PathVariable Long encounterId) {
        // Find all charges
        List<Charge> charges = billingService.getChargesByEncounterId(encounterId);
        Long patientId = null;
        String patientName = null;
        String insuranceProvider = null;
        String policyNumber = null;
        boolean hasInsurance = false;

        // Get patientId directly from the encounter
        Encounter encounter = encounterRepository.findById(encounterId).orElse(null);
        if (encounter != null) {
            patientId = encounter.getPatientId();
        }

        if (!charges.isEmpty()) {
            try {
                Invoice invoice = billingService.generateInvoice(encounterId, patientId);
                if (invoice != null) {
                    if (patientId == null) patientId = invoice.getPatientId();
                    patientName = invoice.getPatientName();
                    insuranceProvider = invoice.getInsuranceProvider();
                    policyNumber = invoice.getPolicyNumber();
                    hasInsurance = invoice.isHasInsurance();
                }
            } catch (Exception ignored) {}
        }
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("charges", charges);
        result.put("patientId", patientId);
        result.put("patientName", patientName);
        result.put("insuranceProvider", insuranceProvider);
        result.put("policyNumber", policyNumber);
        result.put("hasInsurance", hasInsurance);
        return ResponseEntity.ok(result);
    }

    /**
     * REST endpoint to generate and store invoice (only via billing clerk action).
     */
    @PostMapping("/api/billing/generate-invoice")
    @ResponseBody
    public ResponseEntity<?> generateAndStoreInvoice(@RequestParam Long encounterId, @RequestParam Long patientId) {
        try {
            Invoice invoice = billingService.generateInvoice(encounterId, patientId);
            return ResponseEntity.ok(invoice);
        } catch (IllegalStateException e) {
            if ("NO_CHARGES_FOUND".equals(e.getMessage())) {
                return ResponseEntity.badRequest().body("No charges found for this encounter.");
            }
            throw e;
        }
    }
}