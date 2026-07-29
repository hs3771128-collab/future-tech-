package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exam_attempts", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "exam_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamAttempt {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "exam_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID examId;
    
    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;
    
    @Column(precision = 5, scale = 2)
    private BigDecimal score;
    
    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;
    
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
    
    @Column(nullable = false)
    private String status = "STARTED"; // STARTED, SUBMITTED, EVALUATED
    
    @Column(name = "graded_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID gradedBy;
    
    @Column(name = "graded_at")
    private LocalDateTime gradedAt;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }
    }
}
