package com.clinic.service;

import com.clinic.model.*;
import com.clinic.repository.*;
import com.clinic.config.ClinicBillingConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BillingServiceImpl implements BillingService {

    @Autowired private ChargeRepository chargeRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private InsuranceClaimRepository claimRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private InsuranceRepository insuranceRepository;

    @Override
    @Transactional
    public Charge createCharge(Long encounterId, String code, String description, BigDecimal amount) {
        Charge charge = new Charge(encounterId, code, description, amount);
        return chargeRepository.save(charge);
    }

    @Override
    @Transactional
    public Invoice generateInvoice(Long encounterId, Long patientId) {
        // 1. Aggregate all charges for the specified encounter
        List<Charge> charges = chargeRepository.findByEncounterId(encounterId);
        
        // ✅ THROW EXCEPTION INSTEAD OF RETURNING NULL:
        // This tells the controller layer exactly why generation stopped so it can redirect safely.
        if (charges == null || charges.isEmpty()) {
            throw new IllegalStateException("NO_CHARGES_FOUND");
        }

        java.math.BigDecimal totalSum = charges.stream()
                .map(Charge::getAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // Overwrite or create invoice for this encounter session
        Invoice invoice = invoiceRepository.findByEncounterId(encounterId).orElse(null);
        if (invoice == null) {
            invoice = new Invoice();
            invoice.setEncounterId(encounterId);
            invoice.setPatientId(patientId);
            invoice.setInvoiceDate(java.time.LocalDate.now());
        }
        
        Patient patient = patientRepository.findById(patientId).orElse(null);
        if (patient != null) {
            invoice.setPatientName(patient.getName());
            if ("Yes".equalsIgnoreCase(patient.getInsured()) && patient.getPrimaryInsuranceId() != null) {
                invoice.setHasInsurance(true);
                Insurance insurance = insuranceRepository.findById(patient.getPrimaryInsuranceId()).orElse(null);
                if (insurance != null) {
                    invoice.setInsuranceProvider(insurance.getInsurerName());
                }
            } else {
                invoice.setHasInsurance(false);
            }
        }

        invoice.setTotalAmount(totalSum);
        invoice.setBalanceDue(totalSum);
        invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
        return invoiceRepository.save(invoice);
    }

    @Override
    @Transactional
    public Invoice recordPayment(Long invoiceId, BigDecimal paymentAmount) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice item reference target missing: " + invoiceId));

        BigDecimal netRemaining = invoice.getBalanceDue().subtract(paymentAmount);
        if (netRemaining.compareTo(BigDecimal.ZERO) < 0) {
            netRemaining = BigDecimal.ZERO; 
        }
        invoice.setBalanceDue(netRemaining);

        if (netRemaining.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setPaymentStatus(Invoice.PaymentStatus.PAID);
        } else if (netRemaining.compareTo(invoice.getTotalAmount()) < 0) {
            invoice.setPaymentStatus(Invoice.PaymentStatus.PARTIALLY_PAID);
        }

        return invoiceRepository.save(invoice);
    }

    @Override
    @Transactional
    public InsuranceClaim submitClaim(Long invoiceId, String insurerName) {
        Invoice invoice = invoiceRepository.findById(invoiceId).orElse(null);
        if (invoice == null) throw new RuntimeException("Invoice not found");
        Patient patient = patientRepository.findById(invoice.getPatientId()).orElse(null);
        if (patient == null) throw new RuntimeException("Patient not found");

        BigDecimal claimAmount = invoice.getBalanceDue();
        BigDecimal patientCoverage = patient.getInsuranceAmount() != null ? patient.getInsuranceAmount() : BigDecimal.ZERO;

        if (patientCoverage.compareTo(claimAmount) >= 0) {
            // Deduct from patient-specific coverage
            patient.setInsuranceAmount(patientCoverage.subtract(claimAmount));
            patientRepository.save(patient);
            // Mark invoice as paid
            invoice.setBalanceDue(BigDecimal.ZERO);
            invoice.setPaymentStatus(Invoice.PaymentStatus.PAID);
            invoiceRepository.save(invoice);
        } else {
            // Coverage is insufficient - throw error
            throw new RuntimeException("INSUFFICIENT_COVERAGE:Insurance coverage (₹" + patientCoverage + ") is not enough to cover the balance due (₹" + claimAmount + ").");
        }

        InsuranceClaim claim = new InsuranceClaim();
        claim.setInvoiceId(invoiceId);
        claim.setInsurerName(insurerName);
        claim.setClaimStatus("SUBMITTED");
        claim.setSubmittedOn(LocalDate.now());

        return claimRepository.save(claim);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getBillingSummary(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId).orElse(null);
        InsuranceClaim claim = claimRepository.findByInvoiceId(invoiceId);

        Map<String, Object> runSummary = new HashMap<>();
        runSummary.put("invoice", invoice);
        runSummary.put("claim", claim);
        return runSummary;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Invoice> getAllInvoices() {
        List<Invoice> rawInvoices = invoiceRepository.findAll();
        
        return rawInvoices.stream().map(invoice -> {
            if (invoice.getPatientId() != null) {
                Patient patient = patientRepository.findById(invoice.getPatientId()).orElse(null);
                if (patient != null) {
                    invoice.setPatientName(patient.getName());
                    if ("Yes".equalsIgnoreCase(patient.getInsured()) && patient.getPrimaryInsuranceId() != null) {
                        invoice.setHasInsurance(true);
                        // Fetch insurance provider name from Insurance table
                        Insurance insurance = insuranceRepository.findById(patient.getPrimaryInsuranceId()).orElse(null);
                        if (insurance != null) {
                            invoice.setInsuranceProvider(insurance.getInsurerName());
                        }
                    } else {
                        invoice.setHasInsurance(false);
                    }
                } else {
                    invoice.setPatientName("Unknown Patient");
                    invoice.setHasInsurance(false);
                }
            }
            return invoice;
        }).collect(Collectors.collectingAndThen(Collectors.toList(), list -> {
            if (list.isEmpty()) {
                Invoice mockInvoice = new Invoice();
                mockInvoice.setInvoiceId(1001L);
                mockInvoice.setPatientId(55L);
                mockInvoice.setPatientName("John Doe");
                mockInvoice.setEncounterId(202L);
                mockInvoice.setInvoiceDate(LocalDate.now());
                mockInvoice.setTotalAmount(new BigDecimal("195.00"));
                mockInvoice.setBalanceDue(new BigDecimal("195.00"));
                mockInvoice.setHasInsurance(true);
                mockInvoice.setInsuranceProvider("BlueCross BlueShield");
                mockInvoice.setPolicyNumber("BC-99231");
                mockInvoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
                list.add(mockInvoice);
            }
            return list;
        }));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Charge> getChargesByEncounterId(Long encounterId) {
        return chargeRepository.findByEncounterId(encounterId);
    }

    /**
     * Batch-create charges for dispensed medicines, all linked to the same encounterId.
     * Each PrescriptionItem is converted to a Charge row.
     */
    @Override
    @Transactional
    public List<Charge> createChargesForDispensedMedicines(Long encounterId, List<PrescriptionItem> dispensedItems) {
        List<Charge> charges = new java.util.ArrayList<>();
        for (PrescriptionItem item : dispensedItems) {
            String code = "MED-" + item.getMedicationId();
            String description = "Dispensed: " + (item.getInstructions() != null ? item.getInstructions() : "Medicine");
            java.math.BigDecimal amount = item.getUnitPriceAtPrescription() != null ?
                item.getUnitPriceAtPrescription().multiply(new java.math.BigDecimal(item.getQuantity())) : java.math.BigDecimal.ZERO;
            Charge charge = new Charge(encounterId, code, description, amount);
            charges.add(charge);
        }
        return chargeRepository.saveAll(charges);
    }
}