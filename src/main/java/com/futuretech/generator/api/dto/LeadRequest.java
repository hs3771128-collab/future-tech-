package com.futuretech.generator.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class LeadRequest {
    @NotBlank
    private String studentName;
    private String fatherName;
    @NotBlank
    private String phone;
    private String email;
    private String cnic;
    private String collegeName;
    private String collegeClass;
    private String city;
    private String interestedProgram;
    private String source;
    private String sourceDetail;
    private String notes;
    private UUID assignedToId;
    private UUID regionId;
}
