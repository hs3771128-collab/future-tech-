package com.futuretech.student.api.dto;

import com.futuretech.academics.domain.enums.AdmissionType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileUpdateDTO {
    
    private UUID id;
    
    private UUID userId;
    
    @NotBlank(message = "Name is required")
    @Size(min = 3, max = 100, message = "Name must be between 3 and 100 characters")
    private String name;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;
    
    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;
    
    @NotNull(message = "Age is required")
    @Min(value = 16, message = "Age must be at least 16")
    @Max(value = 100, message = "Age must be less than 100")
    private Integer age;
    
    @DecimalMin(value = "0.0", message = "Intermediate marks must be at least 0")
    @DecimalMax(value = "1100.0", message = "Intermediate marks cannot exceed 1100")
    private BigDecimal intermediateMarks;
    
    @Size(max = 200, message = "Prior qualification must not exceed 200 characters")
    private String priorQualification;
    
    @NotNull(message = "Admission type is required")
    private AdmissionType admissionType;
    
    @NotNull(message = "Entry semester is required")
    @Min(value = 1, message = "Entry semester must be at least 1")
    @Max(value = 8, message = "Entry semester cannot exceed 8")
    private Integer entrySemester;
    
    @Min(value = 0, message = "Transfer credits cannot be negative")
    @Max(value = 120, message = "Transfer credits cannot exceed 120")
    private Integer transferCredits;
    
    private UUID admittedProgramId;
    
    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid phone number")
    private String phone;
    
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;
}
