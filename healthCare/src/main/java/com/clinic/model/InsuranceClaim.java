package com.clinic.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "InsuranceClaim")
public class InsuranceClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long claimId;

    @Column(name = "invoice_id", nullable = false) // Explicit translation to database snake_case
    private Long invoiceId;

    @Column(name = "insurer_name", length = 200, nullable = false)
    private String insurerName;

    @Column(name = "claim_status", length = 50, nullable = false)
    private String claimStatus; 

    @Column(name = "submitted_on")
    private LocalDate submittedOn;

    public InsuranceClaim() {}

    // Getters and Setters
    public Long getClaimId() { return claimId; }
    public void setClaimId(Long claimId) { this.claimId = claimId; }

    public Long getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }

    public String getInsurerName() { return insurerName; }
    public void setInsurerName(String insurerName) { this.insurerName = insurerName; }

    public String getClaimStatus() { return claimStatus; }
    public void setClaimStatus(String claimStatus) { this.claimStatus = claimStatus; }

    public LocalDate getSubmittedOn() { return submittedOn; }
    public void setSubmittedOn(LocalDate submittedOn) { this.submittedOn = submittedOn; }
}