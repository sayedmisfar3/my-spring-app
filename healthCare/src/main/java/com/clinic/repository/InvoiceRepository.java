package com.clinic.repository;

import com.clinic.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    
    // ⬇️ ADDED: Find an existing invoice by its encounter context identifier
    Optional<Invoice> findByEncounterId(Long encounterId);

    List<Invoice> findByPatientId(Long patientId);
    
    @Query("SELECT SUM(i.totalAmount) FROM Invoice i WHERE i.invoiceDate >= :startDate")
    Double sumRevenueMonthToDate(@Param("startDate") java.time.LocalDate startDate);

    @Query("SELECT MONTH(i.invoiceDate), SUM(i.totalAmount) FROM Invoice i WHERE YEAR(i.invoiceDate) = :year GROUP BY MONTH(i.invoiceDate)")
    List<Object[]> getMonthlyRevenueTrend(@Param("year") int year);
}