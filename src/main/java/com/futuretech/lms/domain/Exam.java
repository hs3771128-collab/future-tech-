package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exams", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"course_assignment_id", "exam_type"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Exam {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "course_assignment_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID courseAssignmentId;
    
    @Column(name = "exam_type", nullable = false)
    private String examType; // MID, FINAL
    
    @Column(nullable = false)
    private String title;
    
    private String description;
    
    @Column(name = "time_limit_minutes", nullable = false)
    private int timeLimitMinutes;
    
    @Column(name = "max_marks", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxMarks;
    
    @Column(nullable = false)
    private boolean active = false;
    
    @Column(name = "exam_date")
    private LocalDate examDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "location", length = 200)
    private String location;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
