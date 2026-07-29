package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quiz_questions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizQuestion {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "quiz_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID quizId;
    
    @Lob
    @Column(name = "question_text", nullable = false)
    private String questionText;
    
    @Column(name = "option_a", nullable = false)
    private String optionA;
    
    @Column(name = "option_b", nullable = false)
    private String optionB;
    
    @Column(name = "option_c", nullable = false)
    private String optionC;
    
    @Column(name = "option_d", nullable = false)
    private String optionD;
    
    @Column(name = "correct_option", nullable = false)
    private String correctOption; // A, B, C, D
    
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal marks = BigDecimal.ONE;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
