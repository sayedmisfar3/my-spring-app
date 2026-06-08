package com.clinic.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Username cannot be left blank")
    @Size(min = 4, max = 50, message = "Username must be between 4 and 50 characters long")
    @Column(unique = true, nullable = false)
    private String username;

    @NotBlank(message = "Password cannot be left blank")
    @Size(min = 6, message = "Password must be at least 6 characters long")
    @Column(nullable = false)
    private String password;

    @NotBlank(message = "Full name cannot be left blank")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    @Column(nullable = false)
    private String fullName;

    @NotBlank(message = "Email address cannot be left blank")
    @Email(message = "Please provide a valid email address structure")
    @Column(nullable = false)
    private String email;

    // Stores roles cleanly as strings prefixed with "ROLE_" (e.g., ROLE_ADMIN, ROLE_PHYSICIAN)
    @NotBlank(message = "A role must be assigned to this user profile")
    @Column(nullable = false)
    private String role;

    // ========================================================
    // ADDED: Link to tie user credentials to a specific provider
    // ========================================================
    
    @Column(name = "provider_id")
    private Long providerId;

    public Long getProviderId() {
        return providerId;
    }

    public void setProviderId(Long providerId) {
        this.providerId = providerId;
    }
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

   
    

    @Override
    public String toString() {
        return "User [id=" + id + ", username=" + username + ", password=" + password + ", fullName=" + fullName
                + ", email=" + email + ", role=" + role + ", providerId=" + providerId + "]";
    } 
}