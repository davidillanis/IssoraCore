package com.issora.core.application.model;

import com.issora.core.application.model.dto.response.UserResponsePortDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class UserPort {
    private UUID id;
    private String name;
    private String lastName;
    private String email;
    private String dni;
    private String phone;
    private String address;
    private boolean enabled;
    private boolean emailVerified;
    private LocalDate birthDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ApplicationPort> applications;

    public UserPort(UUID id, String name, String lastName, String email, String dni, String phone, String address, boolean enabled, boolean emailVerified, LocalDate birthDate, LocalDateTime createdAt, LocalDateTime updatedAt, List<ApplicationPort> applications) {
        this.id = id;
        this.name = name;
        this.lastName = lastName;
        this.email = email;
        this.dni = dni;
        this.phone = phone;
        this.address = address;
        this.enabled = enabled;
        this.emailVerified = emailVerified;
        this.birthDate = birthDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.applications = applications;
    }

    public UserPort() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ApplicationPort> getApplications() {
        return applications;
    }

    public void setApplications(List<ApplicationPort> applications) {
        this.applications = applications;
    }

    @Override
    public String toString() {
        return "UserPort{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", lastName='" + lastName + '\'' +
                ", email='" + email + '\'' +
                ", dni='" + dni + '\'' +
                ", phone='" + phone + '\'' +
                ", address='" + address + '\'' +
                ", enabled=" + enabled +
                ", emailVerified=" + emailVerified +
                ", birthDate=" + birthDate +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", applications=" + applications +
                '}';
    }

    public UserResponsePortDTO toUserResponsePort(){
        return new UserResponsePortDTO(id, name, lastName, dni, phone, birthDate, address, email, enabled, emailVerified, createdAt, updatedAt);
    }
}
