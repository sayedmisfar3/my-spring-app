package com.clinic.service;

import com.clinic.model.Appointment;
import com.clinic.repository.*;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class DashboardAnalyticsService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final InvoiceRepository invoiceRepository;
    private final EncounterRepository encounterRepository;
    private final MedicationStockRepository stockRepository;
    private final InsuranceClaimRepository claimRepository;
    private final UserRepository userRepository; 

    public DashboardAnalyticsService(PatientRepository patientRepository, 
                                     AppointmentRepository appointmentRepository,
                                     InvoiceRepository invoiceRepository, 
                                     EncounterRepository encounterRepository,
                                     MedicationStockRepository stockRepository, 
                                     InsuranceClaimRepository claimRepository,
                                     UserRepository userRepository) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.invoiceRepository = invoiceRepository;
        this.encounterRepository = encounterRepository;
        this.stockRepository = stockRepository;
        this.claimRepository = claimRepository;
        this.userRepository = userRepository;
    }

    public Map<String, Object> getDashboardMetrics() {
        Map<String, Object> metrics = new HashMap<>();

        // Time limits setup
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        LocalDate firstDayOfMonth = LocalDate.now().withDayOfMonth(1);

        // 1. Core Primary Dashboard Base Numeric Aggregates
        metrics.put("totalPatients", patientRepository.count());
        metrics.put("todaysAppointmentsCount", appointmentRepository.countAppointmentsForToday(startOfDay, endOfDay));
        
        Double revenue = invoiceRepository.sumRevenueMonthToDate(firstDayOfMonth);
        metrics.put("revenueMTD", revenue != null ? revenue : 0.0);
        
        metrics.put("activeCases", patientRepository.countByStatus("ACTIVE"));

        // 2. Bar Chart Data Collection: Groups weekly indices [Mon=0, Tue=1 ... Sun=6]
        LocalDateTime startOfWeek = LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay();
        int[] weeklyCounts = new int[7]; 
        List<Object[]> weeklyDataList = appointmentRepository.countAppointmentsByDayOfWeek(startOfWeek);
        for (Object[] row : weeklyDataList) {
            int dbDayOfWeek = ((Number) row[0]).intValue();
            int adjustedIndex = (dbDayOfWeek == 1) ? 6 : dbDayOfWeek - 2; 
            if (adjustedIndex >= 0 && adjustedIndex < 7) {
                weeklyCounts[adjustedIndex] = ((Number) row[1]).intValue();
            }
        }
        metrics.put("weeklyData", weeklyCounts);

        // 3. Line Chart Data Collection: 12-Month revenue trajectory
        int currentYear = LocalDate.now().getYear();
        double[] revenueTrends = new double[12];
        List<Object[]> monthlyRevenueList = invoiceRepository.getMonthlyRevenueTrend(currentYear);
        for (Object[] row : monthlyRevenueList) {
            int monthIndex = ((Number) row[0]).intValue() - 1;
            if (monthIndex >= 0 && monthIndex < 12) {
                revenueTrends[monthIndex] = ((Number) row[1]).doubleValue();
            }
        }
        metrics.put("revenueValues", revenueTrends);

        // 4. Doughnut Chart Data Collection: Diagnostic Case Segmentation
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        List<Object[]> deptDistributionList = encounterRepository.getDepartmentDistribution();
        for (Object[] row : deptDistributionList) {
            labels.add(row[0] != null ? row[0].toString() : "General Clinic");
            values.add(((Number) row[1]).longValue());
        }
        metrics.put("deptLabels", labels);
        metrics.put("deptValues", values);

        // 5. System Warning Flags Processing
        // FIX: Passing String literal "DRAFT" instead of a missing Enum class parameter
        metrics.put("pendingClaimsCount", claimRepository.countByClaimStatus("DRAFT"));
        metrics.put("lowStockCount", stockRepository.countLowStockMedications());

        // 6. Live List Feed for Dashboard UI
        metrics.put("appointments", appointmentRepository.findAppointmentsForToday(startOfDay, endOfDay));

        // 7. Role Deployment Allocation Matrix & Active Accounts Feed
        metrics.put("countAdmin", userRepository.countByRole("ROLE_ADMIN"));
        metrics.put("countReceptionist", userRepository.countByRole("ROLE_RECEPTIONIST"));
        metrics.put("countPhysician", userRepository.countByRole("ROLE_PHYSICIAN"));
        metrics.put("countNurse", userRepository.countByRole("ROLE_NURSE"));
        metrics.put("countBilling", userRepository.countByRole("ROLE_BILLING_CLERK"));
        metrics.put("countPharmacist", userRepository.countByRole("ROLE_PHARMACIST"));
        metrics.put("allStaffProfiles", userRepository.findAll());

        return metrics;
    }
}