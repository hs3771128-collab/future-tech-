package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "semester_gpa",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "semester_number"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SemesterGpa {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "semester_gpa", precision = 3, scale = 2)
    private BigDecimal semesterGpa;

    @Column(name = "cumulative_gpa_before", precision = 3, scale = 2)
    private BigDecimal cumulativeGpaBefore;

    @Column(name = "cumulative_gpa_after", precision = 3, scale = 2)
    private BigDecimal cumulativeGpaAfter;

    @Column(name = "total_credits_attempted")
    private int totalCreditsAttempted;

    @Column(name = "total_credits_earned")
    private int totalCreditsEarned;

    @Column(nullable = false, length = 15)
    private String status; // COMPLETED, IN_PROGRESS

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
