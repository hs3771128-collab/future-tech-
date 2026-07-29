package com.futuretech.finance.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Master fee structure for academic programs
 * This table serves as the reference for program pricing
 */
@Entity
@Table(name = "fees")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Fee {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "program_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID programId;
    
    @Column(name = "fee_type", nullable = false, length = 50)
    private String feeType; // e.g., "ADMISSION", "SEMESTER", "LAB", "LIBRARY"
    
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "description", length = 200)
    private String description;
    
    @Column(nullable = false)
    private boolean active = true;
    
    @Column(nullable = false)
    private int academicYear;
    
    @Column(name = "semester_number")
    private Integer semesterNumber;
    
    @Column(name = "created_at", nullable = false)
    private java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
    
    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = java.time.LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = java.time.LocalDateTime.now();
    }
}
