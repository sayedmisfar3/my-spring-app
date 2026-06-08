package com.clinic.dto; // Adjust to your actual package structure

import java.time.LocalDateTime;

public class AppointmentDashboardDto {
    private Long appointmentId;
    private LocalDateTime appointmentDateTime;
    private Long patientId;
    private String patientName;
    private String status;
    private Long encounterId;
    private String visitType;

    public AppointmentDashboardDto(Long appointmentId, LocalDateTime appointmentDateTime, Long patientId, String patientName, String status, Long encounterId) {
        this.appointmentId = appointmentId;
        this.appointmentDateTime = appointmentDateTime;
        this.patientId = patientId;
        this.patientName = patientName;
        this.status = status;
        this.encounterId = encounterId;
    }

    public AppointmentDashboardDto(Long appointmentId, LocalDateTime appointmentDateTime, Long patientId, String patientName, String status, Long encounterId, String visitType) {
        this.appointmentId = appointmentId;
        this.appointmentDateTime = appointmentDateTime;
        this.patientId = patientId;
        this.patientName = patientName;
        this.status = status;
        this.encounterId = encounterId;
        this.visitType = visitType;
    }


    // Getters and Setters
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }

    public LocalDateTime getAppointmentDateTime() { return appointmentDateTime; }
    public void setAppointmentDateTime(LocalDateTime appointmentDateTime) { this.appointmentDateTime = appointmentDateTime; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getEncounterId() { return encounterId; }
    public void setEncounterId(Long encounterId) { this.encounterId = encounterId; }
    public String getVisitType() { return visitType; }
    public void setVisitType(String visitType) { this.visitType = visitType; }
}