package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.ExamQuestion;

import java.math.BigDecimal;
import java.util.UUID;

public class ExamQuestionDTO {
    private UUID id;
    private UUID examId;
    private String questionText;
    private String questionType;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctOption;
    private BigDecimal marks;

    public ExamQuestionDTO() {}

    public ExamQuestionDTO(UUID id, UUID examId, String questionText, String questionType,
                           String optionA, String optionB, String optionC, String optionD,
                           String correctOption, BigDecimal marks) {
        this.id = id;
        this.examId = examId;
        this.questionText = questionText;
        this.questionType = questionType;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctOption = correctOption;
        this.marks = marks;
    }

    public static ExamQuestionDTO from(ExamQuestion q) {
        return new ExamQuestionDTO(
            q.getId(), q.getExamId(), q.getQuestionText(), q.getQuestionType(),
            q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD(),
            q.getCorrectOption(), q.getMarks()
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getExamId() { return examId; }
    public void setExamId(UUID examId) { this.examId = examId; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }
    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }
    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }
    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }
    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }
    public String getCorrectOption() { return correctOption; }
    public void setCorrectOption(String correctOption) { this.correctOption = correctOption; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }
}
