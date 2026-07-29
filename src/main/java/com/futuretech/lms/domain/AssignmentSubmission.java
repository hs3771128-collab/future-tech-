package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "assignment_submissions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "assignment_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentSubmission {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "assignment_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID assignmentId;
    
    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;
    
    @Column(name = "submission_url", nullable = false)
    private String submissionUrl;
    
    @Column(name = "student_comments", length = 1000)
    private String studentComments;
    
    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;
    
    @Column(name = "marks_obtained", precision = 5, scale = 2)
    private BigDecimal marksObtained;
    
    @Column(name = "lecturer_feedback", length = 1000)
    private String lecturerFeedback;
    
    @Column(nullable = false)
    private String status = "SUBMITTED"; // SUBMITTED, GRADED, REJECTED
    
    @Column(name = "graded_at")
    private LocalDateTime gradedAt;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}
