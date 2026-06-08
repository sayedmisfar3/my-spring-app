package com.clinic.repository;

import com.clinic.model.MedicationStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MedicationStockRepository extends JpaRepository<MedicationStock, Long> {
    
    // Find stock entries by medicationId
    List<MedicationStock> findByMedicationId(Long medicationId);

    // Find stock entry by medicationId (single fallback result)
    MedicationStock findFirstByMedicationId(Long medicationId);

    // Counts stock items that dropped below threshold levels to trigger real-time UI warnings
    @Query("SELECT COUNT(ms) FROM MedicationStock ms WHERE ms.quantityOnHand <= ms.reorderLevel")
    long countLowStockMedications();
}