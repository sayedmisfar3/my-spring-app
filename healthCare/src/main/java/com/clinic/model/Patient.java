package com.clinic.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMin;

@Entity
@Table(name = "Patient")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long patientId;

    @Column(unique = true, nullable = false)
    // MRN is auto-generated, so no validation annotation
    private String medicalRecordNumber;
    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @Past(message = "Date of birth must be in the past")
    @NotNull(message = "Date of birth is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    private String gender;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be exactly 10 digits (no spaces or dashes)")
    private String phone; // Only digits, no spaces or formatting

    @Email(message = "Invalid email address")
    private String email;

    @NotBlank(message = "Address is required")
    private String address;

    private String status;
    // --- INSURANCE FIELDS (Refactored) ---
    @NotBlank(message = "Insured field is required")
    private String insured; // Yes/No

    private Long primaryInsuranceId; // FK to Insurance (optional)

    @DecimalMin(value = "0.0", inclusive = true, message = "Insurance amount must be positive")
    private java.math.BigDecimal insuranceAmount; // coverage amount

    private String insuranceName; // Store selected insurance name (optional)
    // --- CONVENIENCE METHOD FOR THE FRONTEND ---
    public String getName() {
        if (firstName == null && lastName == null) return "Unknown Patient";
        return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
    }

    // Existing Getters and Setters
    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public String getMedicalRecordNumber() { return medicalRecordNumber; }
    public void setMedicalRecordNumber(String medicalRecordNumber) { this.medicalRecordNumber = medicalRecordNumber; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) {
        if (phone != null) {
            this.phone = phone.trim();
        } else {
            this.phone = null;
        }
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // --- GETTERS AND SETTERS FOR INSURANCE ---
    public String getInsured() { return insured; }
    public void setInsured(String insured) { this.insured = insured; }

    public Long getPrimaryInsuranceId() { return primaryInsuranceId; }
    public void setPrimaryInsuranceId(Long primaryInsuranceId) { this.primaryInsuranceId = primaryInsuranceId; }

    public java.math.BigDecimal getInsuranceAmount() { return insuranceAmount; }
    public void setInsuranceAmount(java.math.BigDecimal insuranceAmount) { this.insuranceAmount = insuranceAmount; }

    public String getInsuranceName() { return insuranceName; }
    public void setInsuranceName(String insuranceName) { this.insuranceName = insuranceName; }
}