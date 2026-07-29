package com.futuretech.generator.api.dto;

import jakarta.validation.constraints.NotBlank;

public record LeadCreateRequest(
    @NotBlank(message = "Student name is required")
    String studentName,
    String fatherName,
    @NotBlank(message = "Phone is required")
    String phone,
    String email,
    String cnic,
    String collegeName,
    String collegeClass,
    String city,
    String interestedProgram,
    String sourceDetail,
    String notes,
    String regionId
) {}
