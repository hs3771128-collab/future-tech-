package com.futuretech.lecturer.api.dto;

import com.futuretech.lecturer.domain.Lecturer;

import java.time.LocalDateTime;
import java.util.UUID;

public class LecturerDTO {
    private UUID id;
    private UUID userId;
    private String name;
    private String email;
    private String department;
    private String designation;
    private String phone;
    private boolean active;
    private LocalDateTime createdAt;

    public LecturerDTO() {}

    public LecturerDTO(UUID id, UUID userId, String name, String email, String department,
                       String designation, String phone, boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.department = department;
        this.designation = designation;
        this.phone = phone;
        this.active = active;
        this.createdAt = createdAt;
    }

    public static LecturerDTO from(Lecturer lecturer) {
        return new LecturerDTO(
            lecturer.getId(),
            lecturer.getUserId(),
            lecturer.getName(),
            lecturer.getEmail(),
            lecturer.getDepartment(),
            lecturer.getDesignation(),
            lecturer.getPhone(),
            lecturer.isActive(),
            lecturer.getCreatedAt()
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
