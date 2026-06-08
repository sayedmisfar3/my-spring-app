package com.clinic.repository;

import com.clinic.model.InsuranceClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InsuranceClaimRepository extends JpaRepository<InsuranceClaim, Long> {
    InsuranceClaim findByInvoiceId(Long invoiceId);
    long countByClaimStatus(String claimStatus);
}