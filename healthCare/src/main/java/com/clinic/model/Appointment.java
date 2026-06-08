package com.clinic.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "appointment")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "appointment_id")
    private Long appointmentId;

    @NotNull(message = "Appointment date/time is required")
    @Column(name = "appointment_date_time", nullable = false)
    private LocalDateTime appointmentDateTime;

    @NotNull(message = "Patient id is required")
    @Column(name = "patient_id")
    private Long patientId;

    @NotNull(message = "Provider id is required")
    @Column(name = "provider_id")
    private Long providerId;

    @NotNull(message = "Duration is required")
    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    // === NATIVE ENUM MAPPING FIX ===
    @Enumerated(EnumType.STRING)
    @Column(name = "status", columnDefinition = "ENUM('SCHEDULED','CHECKED_IN','COMPLETED','CANCELLED','NO_SHOW')")
    private Status status;

    @NotNull(message = "Appointment date/time is required")
    @Column(name = "visit_type")
    private String visitType;

    // Inner Enum Definition matching database entries exactly
    public enum Status {
        SCHEDULED,
        CHECKED_IN,
        COMPLETED,
        CANCELLED,
        NO_SHOW
    }

    // === GETTERS AND SETTERS ===
    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public Long getProviderId() {
        return providerId;
    }

    public void setProviderId(Long providerId) {
        this.providerId = providerId;
    }

    public LocalDateTime getAppointmentDateTime() {
        return appointmentDateTime;
    }

    public void setAppointmentDateTime(LocalDateTime appointmentDateTime) {
        this.appointmentDateTime = appointmentDateTime;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getVisitType() {
        return visitType;
    }

    public void setVisitType(String visitType) {
        this.visitType = visitType;
    }
}