package com.clinic.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "charge")
public class Charge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chargeId") 
    private Integer chargeId;

    @Column(name = "encounter_id", nullable = false)
    private Long encounterId;

    @Column(length = 50, nullable = false)
    private String code;

    @Column(length = 255)
    private String description;

    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal amount;

    public Charge() {}

    public Charge(Long encounterId, String code, String description, BigDecimal amount) {
        this.encounterId = encounterId;
        this.code = code;
        this.description = description;
        this.amount = amount;
    }

    public Integer getChargeId() { return chargeId; }
    public void setChargeId(Integer chargeId) { this.chargeId = chargeId; }

    public Long getEncounterId() { return encounterId; }
    public void setEncounterId(Long encounterId) { this.encounterId = encounterId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}