package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exam_questions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamQuestion {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "exam_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID examId;
    
    @Lob
    @Column(name = "question_text", nullable = false)
    private String questionText;
    
    @Column(name = "question_type", nullable = false)
    private String questionType; // MCQ, DESCRIPTIVE
    
    @Column(name = "option_a")
    private String optionA;
    
    @Column(name = "option_b")
    private String optionB;
    
    @Column(name = "option_c")
    private String optionC;
    
    @Column(name = "option_d")
    private String optionD;
    
    @Column(name = "correct_option")
    private String correctOption; // A, B, C, D (for MCQs)
    
    @Column(nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal marks = BigDecimal.TEN;
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
