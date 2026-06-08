package com.clinic.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "invoice")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "invoiceId") // Handled correctly by your Custom Naming Strategy
    private Long invoiceId;

    private Long patientId;         
    private Long encounterId;       
    private LocalDate invoiceDate;   
    private BigDecimal totalAmount; 
    private BigDecimal balanceDue;  

    // === NATIVE ENUM MAPPING FIX ===
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", columnDefinition = "ENUM('PAID','PARTIALLY_PAID','UNPAID')")
    private PaymentStatus paymentStatus; 

    // Relational metadata properties
    private String patientName;       
    private boolean hasInsurance;     
    private String insuranceProvider; 
    private String policyNumber;     

    // Enum definition
    public enum PaymentStatus {
        PAID, PARTIALLY_PAID, UNPAID
    }

    // --- Standard Getters and Setters ---
    public Long getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getEncounterId() { return encounterId; }
    public void setEncounterId(Long encounterId) { this.encounterId = encounterId; }

    public LocalDate getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(LocalDate invoiceDate) { this.invoiceDate = invoiceDate; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public BigDecimal getBalanceDue() { return balanceDue; }
    public void setBalanceDue(BigDecimal balanceDue) { this.balanceDue = balanceDue; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public boolean isHasInsurance() { return hasInsurance; } 
    public void setHasInsurance(boolean hasInsurance) { this.hasInsurance = hasInsurance; }

    public String getInsuranceProvider() { return insuranceProvider; }
    public void setInsuranceProvider(String insuranceProvider) { this.insuranceProvider = insuranceProvider; }

    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }
}