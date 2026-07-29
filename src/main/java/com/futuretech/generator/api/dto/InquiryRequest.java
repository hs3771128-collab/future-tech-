package com.futuretech.generator.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class InquiryRequest {
    @NotBlank
    private String studentName;
    private String fatherName;
    @NotBlank
    private String phone;
    @Email
    private String email;
    private String collegeName;
    private String collegeClass;
    private String city;
    private String interestedProgram;
    private String sourceDetail;
    private String notes;
}
