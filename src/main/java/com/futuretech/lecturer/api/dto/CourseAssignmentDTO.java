package com.futuretech.lecturer.api.dto;

import com.futuretech.lecturer.domain.CourseAssignment;

import java.time.LocalDateTime;
import java.util.UUID;

public class CourseAssignmentDTO {
    private UUID id;
    private UUID lecturerId;
    private String lecturerName;
    private UUID subjectId;
    private String subjectCode;
    private String subjectName;
    private String semesterCode;
    private boolean active;
    private LocalDateTime createdAt;

    public CourseAssignmentDTO() {}

    public CourseAssignmentDTO(UUID id, UUID lecturerId, String lecturerName, UUID subjectId,
                               String subjectCode, String subjectName, String semesterCode,
                               boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.lecturerId = lecturerId;
        this.lecturerName = lecturerName;
        this.subjectId = subjectId;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.semesterCode = semesterCode;
        this.active = active;
        this.createdAt = createdAt;
    }

    public static CourseAssignmentDTO from(CourseAssignment ca, String lecturerName,
                                           String subjectCode, String subjectName) {
        return new CourseAssignmentDTO(
            ca.getId(),
            ca.getLecturer().getId(),
            lecturerName,
            ca.getSubjectId(),
            subjectCode,
            subjectName,
            ca.getSemesterCode(),
            ca.isActive(),
            ca.getCreatedAt()
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getLecturerId() { return lecturerId; }
    public void setLecturerId(UUID lecturerId) { this.lecturerId = lecturerId; }
    public String getLecturerName() { return lecturerName; }
    public void setLecturerName(String lecturerName) { this.lecturerName = lecturerName; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }
    public String getSubjectCode() { return subjectCode; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
