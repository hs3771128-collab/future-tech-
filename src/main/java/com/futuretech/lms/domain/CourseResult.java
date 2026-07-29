package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "course_results",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "subject_id", "enrollment_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseResult {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;

    @Column(name = "subject_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID subjectId;

    @Column(name = "enrollment_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID enrollmentId;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "quiz_marks", precision = 5, scale = 2)
    private BigDecimal quizMarks;

    @Column(name = "assignment_marks", precision = 5, scale = 2)
    private BigDecimal assignmentMarks;

    @Column(name = "mid_marks", precision = 5, scale = 2)
    private BigDecimal midMarks;

    @Column(name = "final_marks", precision = 5, scale = 2)
    private BigDecimal finalMarks;

    @Column(name = "total_marks", precision = 5, scale = 2)
    private BigDecimal totalMarks;

    @Column(name = "max_marks", precision = 5, scale = 2)
    private BigDecimal maxMarks;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(name = "letter_grade", length = 3)
    private String letterGrade;

    @Column(name = "gpa_points", precision = 3, scale = 2)
    private BigDecimal gpaPoints;

    @Column(name = "credit_hours", nullable = false)
    private int creditHours;

    @Column(nullable = false, length = 10)
    private String status; // PASSED, FAILED

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
