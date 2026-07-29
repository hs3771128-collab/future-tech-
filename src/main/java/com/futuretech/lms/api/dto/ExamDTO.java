package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Exam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public class ExamDTO {
    private UUID id;
    private UUID courseAssignmentId;
    private String examType;
    private String title;
    private String description;
    private int timeLimitMinutes;
    private BigDecimal maxMarks;
    private boolean active;
    private LocalDate examDate;
    private LocalTime startTime;
    private String location;
    private LocalDateTime createdAt;

    public ExamDTO() {}

    public ExamDTO(UUID id, UUID courseAssignmentId, String examType, String title,
                   String description, int timeLimitMinutes, BigDecimal maxMarks,
                   boolean active, LocalDate examDate, LocalTime startTime,
                   String location, LocalDateTime createdAt) {
        this.id = id;
        this.courseAssignmentId = courseAssignmentId;
        this.examType = examType;
        this.title = title;
        this.description = description;
        this.timeLimitMinutes = timeLimitMinutes;
        this.maxMarks = maxMarks;
        this.active = active;
        this.examDate = examDate;
        this.startTime = startTime;
        this.location = location;
        this.createdAt = createdAt;
    }

    public static ExamDTO from(Exam exam) {
        return new ExamDTO(
            exam.getId(),
            exam.getCourseAssignmentId(),
            exam.getExamType(),
            exam.getTitle(),
            exam.getDescription(),
            exam.getTimeLimitMinutes(),
            exam.getMaxMarks(),
            exam.isActive(),
            exam.getExamDate(),
            exam.getStartTime(),
            exam.getLocation(),
            exam.getCreatedAt()
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCourseAssignmentId() { return courseAssignmentId; }
    public void setCourseAssignmentId(UUID courseAssignmentId) { this.courseAssignmentId = courseAssignmentId; }
    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(int timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public BigDecimal getMaxMarks() { return maxMarks; }
    public void setMaxMarks(BigDecimal maxMarks) { this.maxMarks = maxMarks; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDate getExamDate() { return examDate; }
    public void setExamDate(LocalDate examDate) { this.examDate = examDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
