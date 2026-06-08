package com.clinic.service;

import com.clinic.model.Encounter;
import com.clinic.model.Appointment;
import com.clinic.model.Charge;
import com.clinic.model.Insurance;
import com.clinic.model.Invoice;
import com.clinic.model.Prescription;
import com.clinic.model.PrescriptionItem;
import com.clinic.model.Medication;

import com.clinic.repository.EncounterRepository;
import com.clinic.repository.AppointmentRepository;
import com.clinic.repository.ChargeRepository;
import com.clinic.repository.InsuranceRepository;
import com.clinic.repository.InvoiceRepository;
import com.clinic.repository.PrescriptionRepository;
import com.clinic.repository.MedicationRepository;
import com.clinic.repository.PrescriptionItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class EMRService {

    private final EncounterRepository encounterRepository;
    private final AppointmentRepository appointmentRepository;
    private final ChargeRepository chargeRepository;
    private final InsuranceRepository insuranceRepository;
    private final InvoiceRepository invoiceRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicationRepository medicationRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;

    public EMRService(EncounterRepository encounterRepository, 
                      AppointmentRepository appointmentRepository,
                      ChargeRepository chargeRepository,
                      InsuranceRepository insuranceRepository,
                      InvoiceRepository invoiceRepository,
                      PrescriptionRepository prescriptionRepository,
                      MedicationRepository medicationRepository,
                      PrescriptionItemRepository prescriptionItemRepository) {
        this.encounterRepository = encounterRepository;
        this.appointmentRepository = appointmentRepository;
        this.chargeRepository = chargeRepository;
        this.insuranceRepository = insuranceRepository;
        this.invoiceRepository = invoiceRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.medicationRepository = medicationRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
    }

    // --- SPLIT BUTTON: Save prescription from doctor ---
    @Transactional
    public void savePrescriptionFromDoctor(Long patientId, Long providerId, Long encounterId, 
                                           Long medicationId, Integer quantity, String instructions) {
        
        // 1. Initialize and build the master Prescription record
        Prescription prescription = new Prescription();
        prescription.setPatientId(patientId);
        prescription.setEncounterId(encounterId); 
        prescription.setCreatedAt(LocalDateTime.now());
        prescription.setPrescribedDate(LocalDateTime.now());
        prescription.setStatus(Prescription.PrescriptionStatus.PENDING);
        Prescription savedRx = prescriptionRepository.save(prescription);

        // 2. Initialize and bind the transactional Prescription Line Item
        PrescriptionItem item = new PrescriptionItem();
        item.setPrescriptionId(savedRx.getPrescriptionId());
        item.setMedicationId(medicationId);
        item.setQuantity(quantity);
        item.setInstructions(instructions);
        prescriptionItemRepository.save(item);
    }

    @Transactional
    public void savePrescriptionWithAllItems(Long patientId, Long providerId, Long encounterId,
                                             List<PrescriptionItem> items) {
        // Reuse existing prescription for same encounter if it already exists
        Prescription savedRx = prescriptionRepository.findByEncounterId(encounterId).orElse(null);
        
        if (savedRx == null) {
            // Create new prescription only if none exists for this encounter
            Prescription prescription = new Prescription();
            prescription.setPatientId(patientId);
            prescription.setEncounterId(encounterId);
            prescription.setCreatedAt(LocalDateTime.now());
            prescription.setPrescribedDate(LocalDateTime.now());
            prescription.setStatus(Prescription.PrescriptionStatus.PENDING);
            savedRx = prescriptionRepository.save(prescription);
        }

        // Add all medicine items under the same prescription ID
        for (PrescriptionItem item : items) {
            PrescriptionItem newItem = new PrescriptionItem();
            newItem.setPrescriptionId(savedRx.getPrescriptionId());
            newItem.setMedicationId(item.getMedicationId());
            newItem.setQuantity(item.getQuantity());
            newItem.setInstructions(item.getInstructions());
            prescriptionItemRepository.save(newItem);
        }
    }
    @Transactional
    public Encounter createEncounterWithPrescriptions(Encounter encounter, Long appointmentId, List<com.clinic.model.PrescriptionItem> medications) {
        // Save encounter
        encounter.setEncounterDate(java.time.LocalDateTime.now());
        encounter.setAppointmentId(appointmentId);
        Encounter savedEncounter = encounterRepository.save(encounter);

        // Mark appointment as completed
        appointmentRepository.findById(appointmentId).ifPresent(appointment -> {
            appointment.setStatus(Appointment.Status.COMPLETED);
            appointmentRepository.save(appointment);
        });

        // Create Prescription and PrescriptionItems if medications are provided
        if (medications != null && !medications.isEmpty()) {
            Prescription rx = new Prescription();
            rx.setEncounterId(savedEncounter.getEncounterId());
            rx.setPatientId(savedEncounter.getPatientId());
            rx.setStatus(Prescription.PrescriptionStatus.PENDING);
            rx.setCreatedAt(java.time.LocalDateTime.now());
            Prescription savedRx = prescriptionRepository.save(rx);

            for (com.clinic.model.PrescriptionItem item : medications) {
                item.setPrescriptionId(savedRx.getPrescriptionId());
                prescriptionItemRepository.save(item);
            }
        }

        // Update invoice
        updateOrCreateInvoiceForEncounter(savedEncounter);
        return savedEncounter;
    }

    @Transactional(readOnly = true)
    public Encounter getEncounterById(Long encounterId) {
        return encounterRepository.findById(encounterId).orElse(null);
    }

    @Transactional(readOnly = true)
    public Encounter getEncounterByAppointmentId(Long appointmentId) {
        List<Encounter> encounters = encounterRepository.findByAppointmentId(appointmentId);
        return encounters.isEmpty() ? null : encounters.get(0);
    }

    @Transactional
    public Encounter createEncounter(Encounter encounter, Long appointmentId) {
        // Validate that current time is within the appointment window (start to start + duration)
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found for ID: " + appointmentId));

        LocalDateTime apptStart = appointment.getAppointmentDateTime();
        int duration = (appointment.getDurationMinutes() != null) ? appointment.getDurationMinutes() : 30;
        LocalDateTime apptEnd = apptStart.plusMinutes(duration);
        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(apptStart)) {
            throw new RuntimeException("Cannot create encounter before appointment start time (" + apptStart + ").");
        }
        if (now.isAfter(apptEnd)) {
            throw new RuntimeException("Encounter window has expired. Appointment was scheduled from " + apptStart + " to " + apptEnd + ".");
        }

        encounter.setEncounterDate(now);
        encounter.setAppointmentId(appointmentId);
        Encounter savedEncounter = encounterRepository.save(encounter);

        appointment.setStatus(Appointment.Status.COMPLETED);
        appointmentRepository.save(appointment);

        // --- Add visit type charge if not already present ---
        String visitType = appointment.getVisitType();
        if (visitType != null && !visitType.isBlank()) {
            java.math.BigDecimal visitCharge = com.clinic.config.ClinicBillingConfig.getDoctorServiceCharge(visitType);
            boolean alreadyExists = chargeRepository.findByEncounterId(savedEncounter.getEncounterId())
                .stream().anyMatch(c -> "VISIT".equalsIgnoreCase(c.getCode()));
            if (!alreadyExists) {
                Charge charge = new Charge();
                charge.setEncounterId(savedEncounter.getEncounterId());
                charge.setCode("VISIT");
                charge.setDescription("Doctor Visit Charge (" + visitType + ")");
                charge.setAmount(visitCharge);
                chargeRepository.save(charge);
            }
        }

        return savedEncounter;
    }

    /**
     * ✅ FIXED: Persists the Prescription AND appends the treatment narrative BEFORE 
     * evaluating the billing invoice so your starting totals match perfectly.
     */
    @Transactional
    public Encounter createEncounterWithPrescription(Encounter encounter, Long appointmentId, Long medicationId, String dosageNotes) {
        Medication selectedMedication = null;

        if (medicationId != null) {
            Optional<Medication> medOpt = medicationRepository.findById(medicationId);
            if (medOpt.isPresent()) {
                selectedMedication = medOpt.get();
                
                String prescriptionLine = "💊 OUTBOUND MEDICATION ORDER: " 
                        + selectedMedication.getName() + " (" + selectedMedication.getStrength() + ") "
                        + "\n   ↳ Dosage/Frequency: " + dosageNotes;
                
                if (encounter.getTreatmentPlan() == null || encounter.getTreatmentPlan().isBlank()) {
                    encounter.setTreatmentPlan(prescriptionLine);
                } else {
                    encounter.setTreatmentPlan(encounter.getTreatmentPlan() + "\n\n" + prescriptionLine);
                }
            }
        }

        // 1. Save core encounter data and change appointment status first
        encounter.setEncounterDate(LocalDateTime.now());
        encounter.setAppointmentId(appointmentId);
        Encounter savedEncounter = encounterRepository.save(encounter);

        appointmentRepository.findById(appointmentId).ifPresent(appointment -> {
            appointment.setStatus(Appointment.Status.COMPLETED); 
            appointmentRepository.save(appointment);
        });

        // 2. Map and save prescription items before running financial totals
        if (selectedMedication != null) {
            Prescription rx = new Prescription();
            rx.setEncounterId(savedEncounter.getEncounterId());
            rx.setPatientId(savedEncounter.getPatientId());
            rx.setStatus(Prescription.PrescriptionStatus.PENDING);
            rx.setCreatedAt(LocalDateTime.now());
            prescriptionRepository.save(rx);
        }

        // 3. Run invoice initialization check now that dependencies are stored safely
        updateOrCreateInvoiceForEncounter(savedEncounter);

        return savedEncounter;
    }

    /**
     * ✅ REFACTORED UTILITY: Prevents code duplication between standard and medication encounters
     */
    private void updateOrCreateInvoiceForEncounter(Encounter encounter) {
        List<Charge> charges = chargeRepository.findByEncounterId(encounter.getEncounterId());
        
        BigDecimal totalBilled = charges.stream()
                                        .map(Charge::getAmount)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Ensure invoice structures exist if there are charges, or default to an empty invoice base if required
        if (totalBilled.compareTo(BigDecimal.ZERO) >= 0) {
            Optional<Invoice> existingInvoiceOpt = invoiceRepository.findByEncounterId(encounter.getEncounterId());
            
            Invoice invoice;
            if (existingInvoiceOpt.isPresent()) {
                invoice = existingInvoiceOpt.get();
            } else {
                invoice = new Invoice();
                invoice.setEncounterId(encounter.getEncounterId());
                invoice.setPatientId(encounter.getPatientId());
                invoice.setInvoiceDate(LocalDate.now());
                invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID); 
            }
            
            invoice.setTotalAmount(totalBilled);
            invoice.setBalanceDue(totalBilled); 
            
            Insurance insurance = insuranceRepository.findById(encounter.getPatientId()).orElse(null);
            if (insurance != null) {
                invoice.setHasInsurance(true);
                invoice.setInsuranceProvider(insurance.getInsurerName());
            } else {
                invoice.setHasInsurance(false);
            }
            
            invoiceRepository.save(invoice);
        }
    }

    @Transactional
    public void fulfillPrescriptionAndInvoice(Long prescriptionId, String medName, BigDecimal medicationCost) {
        Optional<Prescription> rxOpt = prescriptionRepository.findById(prescriptionId);
        if (rxOpt.isPresent()) {
            Prescription prescription = rxOpt.get();
            if (prescription.getStatus() == Prescription.PrescriptionStatus.PENDING) {
                
                prescription.setStatus(Prescription.PrescriptionStatus.DISPENSED);
                prescriptionRepository.save(prescription);

                Charge rxCharge = new Charge();
                rxCharge.setEncounterId(prescription.getEncounterId());
                rxCharge.setCode("RX-" + prescriptionId);
                rxCharge.setDescription("Dispensed Medication Charge: " + medName);
                rxCharge.setAmount(medicationCost);
                chargeRepository.save(rxCharge);

                List<Charge> allCharges = chargeRepository.findByEncounterId(prescription.getEncounterId());
                BigDecimal newTotalBilled = allCharges.stream()
                                                      .map(Charge::getAmount)
                                                      .reduce(BigDecimal.ZERO, BigDecimal::add);

                Optional<Invoice> invoiceOpt = invoiceRepository.findByEncounterId(prescription.getEncounterId());
                if (invoiceOpt.isPresent()) {
                    Invoice targetInvoice = invoiceOpt.get();
                    targetInvoice.setTotalAmount(newTotalBilled);
                    targetInvoice.setBalanceDue(newTotalBilled);
                    invoiceRepository.save(targetInvoice);
                } else {
                    Invoice fallbackInvoice = new Invoice();
                    fallbackInvoice.setEncounterId(prescription.getEncounterId());
                    fallbackInvoice.setPatientId(prescription.getPatientId());
                    fallbackInvoice.setInvoiceDate(LocalDate.now());
                    fallbackInvoice.setTotalAmount(newTotalBilled);
                    fallbackInvoice.setBalanceDue(newTotalBilled);
                    fallbackInvoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
                    fallbackInvoice.setHasInsurance(false);
                    invoiceRepository.save(fallbackInvoice);
                }
            }
        }
    }

    @Transactional
    public Encounter recordVitals(Long encounterId, String chiefComplaint) {
        Optional<Encounter> encounterOpt = encounterRepository.findById(encounterId);
        if (encounterOpt.isPresent()) {
            Encounter encounter = encounterOpt.get();
            encounter.setChiefComplaint(chiefComplaint);
            return encounterRepository.save(encounter);
        }
        throw new RuntimeException("Target baseline encounter log not found for ID: " + encounterId);
    }

    @Transactional
    public Encounter addClinicalNote(Long encounterId, String diagnosis, String treatmentPlan) {
        Optional<Encounter> encounterOpt = encounterRepository.findById(encounterId);
        if (encounterOpt.isPresent()) {
            Encounter encounter = encounterOpt.get();
            encounter.setDiagnosis(diagnosis);
            encounter.setTreatmentPlan(treatmentPlan);
            return encounterRepository.save(encounter);
        }
        throw new RuntimeException("Target encounter record matrix not found for ID: " + encounterId);
    }

    @Transactional(readOnly = true)
    public List<Encounter> getPatientHistory(Long patientId) {
        return encounterRepository.findByPatientIdOrderByEncounterDateDesc(patientId);
    }
}