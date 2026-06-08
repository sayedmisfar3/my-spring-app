package com.clinic.config;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class ClinicBillingConfig {
    
    private static final Map<String, BigDecimal> visitTypeCharges = new HashMap<>();

    static {
        // Visit Classification -> Base Doctor Service Pricing Maps
        visitTypeCharges.put("CONSULTATION", new BigDecimal("150.00"));
        visitTypeCharges.put("FOLLOW_UP", new BigDecimal("75.00"));
        visitTypeCharges.put("ROUTINE_CHECKUP", new BigDecimal("100.00"));
        visitTypeCharges.put("EMERGENCY", new BigDecimal("300.00"));
    }

    public static BigDecimal getDoctorServiceCharge(String visitType) {
        if (visitType == null) {
            return new BigDecimal("120.00"); // Standard Default fallback price
        }
        return visitTypeCharges.getOrDefault(visitType.toUpperCase().trim(), new BigDecimal("120.00"));
    }
}