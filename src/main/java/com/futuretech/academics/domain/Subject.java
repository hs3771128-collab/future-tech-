package com.futuretech.academics.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "subjects", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"program_id", "subject_code"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subject {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "program_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID programId;
    
    @Column(name = "subject_code", nullable = false)
    private String subjectCode;
    
    @Column(name = "subject_name", nullable = false)
    private String subjectName;
    
    @Column(name = "credit_hours", nullable = false)
    private int creditHours;
    
    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;
    
    @Column(nullable = false)
    private boolean active = true;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", insertable = false, updatable = false)
    private AcademicProgram program;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
