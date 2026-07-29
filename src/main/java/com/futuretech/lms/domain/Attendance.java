package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "attendance",
       uniqueConstraints = @UniqueConstraint(columnNames = {"lecture_id", "student_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Attendance {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "lecture_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID lectureId;

    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "marked_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID markedBy;

    @Column(name = "marked_at", nullable = false)
    private LocalDateTime markedAt;

    @Column(length = 500)
    private String notes;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (markedAt == null) {
            markedAt = LocalDateTime.now();
        }
    }
}
