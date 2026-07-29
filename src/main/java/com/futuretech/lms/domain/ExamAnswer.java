package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exam_answers", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"exam_attempt_id", "question_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamAnswer {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "exam_attempt_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID examAttemptId;
    
    @Column(name = "question_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID questionId;
    
    @Column(name = "selected_option")
    private String selectedOption; // A, B, C, D (for MCQ questions)
    
    @Lob
    @Column(name = "descriptive_answer")
    private String descriptiveAnswer; // for Descriptive questions
    
    @Column(name = "marks_obtained", precision = 4, scale = 2)
    private BigDecimal marksObtained;
    
    @Column(nullable = false)
    private boolean graded = false;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
