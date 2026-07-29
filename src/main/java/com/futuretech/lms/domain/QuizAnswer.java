package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quiz_answers",
       uniqueConstraints = @UniqueConstraint(columnNames = {"quiz_attempt_id", "question_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizAnswer {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "quiz_attempt_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID quizAttemptId;

    @Column(name = "question_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID questionId;

    @Column(name = "selected_option", length = 10)
    private String selectedOption;

    @Column(name = "is_correct", nullable = false)
    private boolean isCorrect;

    @Column(name = "marks_obtained", nullable = false, precision = 4, scale = 2)
    private BigDecimal marksObtained;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
