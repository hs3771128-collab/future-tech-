package com.futuretech.lecturer.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "course_assignments", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"lecturer_id", "subject_id", "semester_code"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseAssignment {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "lecturer_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID lecturerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lecturer_id", insertable = false, updatable = false)
    private Lecturer lecturer;
    
    @Column(name = "subject_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID subjectId;
    
    @Column(name = "semester_code", nullable = false)
    private String semesterCode;
    
    @Column(nullable = false)
    private boolean active = true;
    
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
