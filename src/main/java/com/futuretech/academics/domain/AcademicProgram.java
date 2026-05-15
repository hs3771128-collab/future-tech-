package com.futuretech.academics.domain;

import com.futuretech.academics.domain.enums.AdmissionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_programs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AcademicProgram {
    
    @Id
    private UUID id;
    
    @Column(name = "program_code", nullable = false, unique = true)
    private String programCode;
    
    @Column(name = "program_name", nullable = false)
    private String programName;
    
    @Lob
    @Column(name = "description")
    private String description;
    
    @Column(name = "total_credits", nullable = false)
    private int totalCredits;
    
    @Column(name = "program_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal programFee;
    
    @Column(name = "duration_years", nullable = false)
    private int durationYears;
    
    @Column(nullable = false)
    private boolean active = true;
    
    // New fields for eligibility and enrollment management
    @Column(name = "minimum_marks", precision = 5, scale = 2)
    private BigDecimal minimumMarks = BigDecimal.ZERO;
    
    @Column(name = "max_seats")
    private Integer maxSeats = 100;
    
    @Column(name = "credits_per_semester")
    private Integer creditsPerSemester = 21;
    
    @Column(name = "enrollment_start_date")
    private LocalDate enrollmentStartDate;
    
    @Column(name = "enrollment_end_date")
    private LocalDate enrollmentEndDate;
    
    @Column(name = "late_enrollment_fee", precision = 10, scale = 2)
    private BigDecimal lateEnrollmentFee = BigDecimal.ZERO;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
