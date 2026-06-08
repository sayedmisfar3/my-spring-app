package com.clinic.service;

import com.clinic.model.Charge;
import com.clinic.model.Invoice;
import com.clinic.model.InsuranceClaim;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.clinic.model.PrescriptionItem;

public interface BillingService {
    Charge createCharge(Long encounterId, String code, String description, BigDecimal amount);
    /**
     * Only called by billing clerk UI after explicit user action.
     */
    Invoice generateInvoice(Long encounterId, Long patientId);
    Invoice recordPayment(Long invoiceId, BigDecimal paymentAmount);
    InsuranceClaim submitClaim(Long invoiceId, String insurerName);
    Map<String, Object> getBillingSummary(Long invoiceId);
    List<Invoice> getAllInvoices();

    /**
     * Fetch all charges for a given encounterId (for billing preview UI).
     */
    List<Charge> getChargesByEncounterId(Long encounterId);

    /**
     * Batch-create charges for dispensed medicines, all linked to the same encounterId.
     * Each PrescriptionItem is converted to a Charge row.
     */
    List<Charge> createChargesForDispensedMedicines(Long encounterId, List<PrescriptionItem> dispensedItems);
}