package com.clinic.service;

import com.clinic.model.*;
import com.clinic.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PharmacyService {

    private final MedicationRepository medicationRepo;
    private final MedicationStockRepository stockRepo;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final ChargeRepository chargeRepository;

    public PharmacyService(MedicationRepository medicationRepo, 
                           MedicationStockRepository stockRepo,
                           PrescriptionRepository prescriptionRepository,
                           PrescriptionItemRepository prescriptionItemRepository,
                           ChargeRepository chargeRepository) {
        this.medicationRepo = medicationRepo;
        this.stockRepo = stockRepo;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.chargeRepository = chargeRepository;
    }

    @Transactional
    public Medication createPrescription(Medication medication) {
        if (medication.getStatus() == null) {
            medication.setStatus(MedicationStatus.ACTIVE);
        }
        return medicationRepo.save(medication);
    }

    @Transactional
    public Prescription issuePrescriptionFromDoctorAdvice(Long encounterId, Long patientId, Long nurseId, List<PrescriptionItem> items) {
        Prescription prescription = prescriptionRepository.findByEncounterId(encounterId)
                .orElse(new Prescription());
        
        prescription.setEncounterId(encounterId);
        prescription.setPatientId(patientId);
        prescription.setCreatedAt(LocalDateTime.now());
        prescription.setPrescribedDate(LocalDateTime.now());
        prescription.setStatus(Prescription.PrescriptionStatus.PENDING);
        Prescription savedPrescription = prescriptionRepository.save(prescription);

        for (PrescriptionItem item : items) {
            Medication med = medicationRepo.findById(item.getMedicationId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid Medication Profile ID"));
            
            item.setPrescriptionId(savedPrescription.getPrescriptionId());
            item.setUnitPriceAtPrescription(med.getUnitPrice());
            prescriptionItemRepository.save(item);
        }
        return savedPrescription;
    }

    public List<Prescription> getPendingPharmacyOrders() {
        return prescriptionRepository.findByStatus(Prescription.PrescriptionStatus.PENDING);
    }

    @Transactional
    public MedicationStock dispenseMedication(Long stockId, BigDecimal quantity) {
        MedicationStock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Inventory Stock profile record #" + stockId + " not found."));

        BigDecimal currentQty = stock.getQuantityOnHand() != null ? stock.getQuantityOnHand() : BigDecimal.ZERO;
        BigDecimal newQty = currentQty.subtract(quantity);
        
        if (newQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Action Halted: Insufficient stock units. Attempted to dispense " 
                    + quantity + " units, but only " + currentQty + " exist.");
        }

        stock.setQuantityOnHand(newQty);
        stock.setLastUpdated(LocalDateTime.now());
        MedicationStock savedStock = stockRepo.save(stock);

        Medication med = medicationRepo.findById(stock.getMedicationId()).orElse(null);
        if (med != null) {
            BigDecimal totalItemCost = med.getUnitPrice().multiply(quantity);
            
            // FIX: Query the actual active tracking context to retrieve the real Encounter ID
            // Fall back to medication identifier only if structural check fails completely
            Long targetEncounterId = 0L;
            List<PrescriptionItem> matchedItems = prescriptionItemRepository.findByPrescriptionId(med.getMedicationId());
            if (matchedItems != null && !matchedItems.isEmpty()) {
                Prescription parentRx = prescriptionRepository.findById(matchedItems.get(0).getPrescriptionId()).orElse(null);
                if (parentRx != null && parentRx.getEncounterId() != null) {
                    targetEncounterId = parentRx.getEncounterId();
                }
            }

            Charge rxCharge = new Charge(
                targetEncounterId,
                med.getNdcCode() != null ? med.getNdcCode() : "RX-MED",
                "Dispensed: " + med.getName() + " x" + quantity,
                totalItemCost
            );
            chargeRepository.save(rxCharge);
        }

        return savedStock;
    }

    @Transactional
    public void processDispensationAndFulfill(Long prescriptionId) {
        Prescription rx = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new RuntimeException("Prescription lookup failure: " + prescriptionId));
        
        if (rx.getStatus() == Prescription.PrescriptionStatus.DISPENSED) {
            return;
        }

        List<PrescriptionItem> items = prescriptionItemRepository.findByPrescriptionId(prescriptionId);

        for (PrescriptionItem item : items) {
            Medication med = medicationRepo.findById(item.getMedicationId()).orElse(null);
            MedicationStock stock = stockRepo.findFirstByMedicationId(item.getMedicationId());
            
            if (stock != null && med != null) {
                BigDecimal quantityToDispense = new BigDecimal(item.getQuantity());
                BigDecimal currentStock = stock.getQuantityOnHand() != null ? stock.getQuantityOnHand() : BigDecimal.ZERO;

                if (currentStock.compareTo(quantityToDispense) < 0) {
                    throw new IllegalArgumentException("Action Halted: Insufficient units for: " + med.getName());
                }

                stock.setQuantityOnHand(currentStock.subtract(quantityToDispense));
                stock.setLastUpdated(LocalDateTime.now());
                stockRepo.save(stock);

                BigDecimal totalItemCost = med.getUnitPrice().multiply(quantityToDispense);
                Long cleanEncounterId = (rx.getEncounterId() != null && rx.getEncounterId() != 0L) ? rx.getEncounterId() : rx.getPrescriptionId();

                Charge rxCharge = new Charge(
                    cleanEncounterId,
                    med.getNdcCode() != null ? med.getNdcCode() : "RX-MED",
                    "Dispensed Medication: " + med.getName() + " x" + item.getQuantity(),
                    totalItemCost
                );
                chargeRepository.save(rxCharge);
            }
        }

        rx.setStatus(Prescription.PrescriptionStatus.DISPENSED);
        prescriptionRepository.save(rx);
    }

    @Transactional
    public MedicationStock reorderMedication(Long stockId, BigDecimal reorderQty) {
        MedicationStock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Inventory Stock record #" + stockId + " not found."));

        BigDecimal currentQty = stock.getQuantityOnHand() != null ? stock.getQuantityOnHand() : BigDecimal.ZERO;
        stock.setQuantityOnHand(currentQty.add(reorderQty));
        stock.setLastUpdated(LocalDateTime.now());
        return stockRepo.save(stock);
    }

    public List<MedicationStock> getMedicationStock(Long medicationId) {
        return stockRepo.findByMedicationId(medicationId);
    }

    public List<Medication> getAllMedications() {
        return medicationRepo.findAll();
    }
}