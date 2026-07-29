package com.futuretech.student.domain;

import com.futuretech.academics.domain.enums.AdmissionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "students")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Student {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "roll_number", unique = true)
    private String rollNumber;

    @Builder.Default
    @Column(name = "current_semester")
    private Integer currentSemester = 1;

    @Column(name = "user_id", unique = true, nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID userId;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(name = "intermediate_marks", precision = 6, scale = 2)
    private BigDecimal intermediateMarks;
    
    @Column(name = "prior_qualification")
    private String priorQualification;
    
    @Column(name = "prior_institution")
    private String priorInstitution;
    
@Builder.Default
    private Integer age = 0;

    private LocalDate dateOfBirth;
    
    @Column(name = "admission_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AdmissionType admissionType;
    
    @Column(name = "entry_semester")
    private Integer entrySemester;
    
    @Builder.Default
    @Column(name = "transfer_credits")
    private Integer transferCredits = 0;
    
    @Column(name = "admitted_program_id")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID admittedProgramId;
    
    @Column(name = "profile_completed", nullable = false)
    private boolean profileCompleted = false;
    
    private Double gpa;
    
    @Builder.Default
    @Column(name = "completed_credits")
    private Integer completedCredits = 0;
    
    @Column(name = "phone")
    private String phone;
    
    @Column(name = "address")
    private String address;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
    
    public void markProfileCompleted() {
        this.profileCompleted = true;
    }
    
    public void updateGPA(Double gpa) {
        this.gpa = gpa;
    }
    
    public void addCompletedCredits(int credits) {
        this.completedCredits = (this.completedCredits == null ? 0 : this.completedCredits) + credits;
    }
}

