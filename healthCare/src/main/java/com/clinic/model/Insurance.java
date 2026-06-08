package com.clinic.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "insurance")
public class Insurance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // ⬇️ FIX: Map to the physical column name (Change to "id" if your DB uses just "id")
    @Column(name = "insurance_id") 
    private Long insuranceId;

    // ⬇️ FIX: Map insurerName to the database's snake_case column layout
    @Column(name = "insurer_name", nullable = false, unique = true)
    private String insurerName;

    // ⬇️ FIX: Map coverageAmount to the database's snake_case column layout
    @Column(name = "coverage_amount", nullable = false)
    private BigDecimal coverageAmount;

    // Getters & Setters
    public Long getInsuranceId() { return insuranceId; }
    public void setInsuranceId(Long insuranceId) { this.insuranceId = insuranceId; }

    public String getInsurerName() { return insurerName; }
    public void setInsurerName(String insurerName) { this.insurerName = insurerName; }

    public BigDecimal getCoverageAmount() { return coverageAmount; }
    public void setCoverageAmount(BigDecimal coverageAmount) { this.coverageAmount = coverageAmount; }
}