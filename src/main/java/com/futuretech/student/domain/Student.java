package com.futuretech.student.domain;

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
@Table(name = "students")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Student {
    
    @Id
    private UUID id;
    
    @Column(name = "user_id", unique = true, nullable = false)
    private UUID userId;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(name = "intermediate_marks", precision = 6, scale = 2)
    private BigDecimal intermediateMarks;
    
    @Column(name = "prior_qualification")
    private String priorQualification;
    
    private int age;
    
    private LocalDate dateOfBirth;
    
    @Column(name = "admission_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AdmissionType admissionType;
    
    @Column(name = "entry_semester")
    private Integer entrySemester;
    
    @Column(name = "transfer_credits")
    private int transferCredits = 0;
    
    @Column(name = "admitted_program_id")
    private UUID admittedProgramId;
    
    @Column(name = "profile_completed", nullable = false)
    private boolean profileCompleted = false;
    
    private Double gpa;
    
    @Column(name = "completed_credits")
    private int completedCredits = 0;
    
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
        this.completedCredits += credits;
    }
}

