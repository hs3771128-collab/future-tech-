package com.futuretech.student.api.dto;

import com.futuretech.academics.domain.enums.AdmissionType;
import java.time.LocalDate;
import java.util.UUID;

public class StudentProfileDTO {
    private UUID id;
    private UUID userId;
    private String rollNumber;
    private String name;
    private String email;
    private Double intermediateMarks;
    private String priorQualification;
    private String priorInstitution;
    private Integer age;
    private LocalDate dateOfBirth;
    private AdmissionType admissionType;
    private Integer entrySemester;
    private Integer transferCredits;
    private UUID admittedProgramId;
    private Double gpa;
    private Integer completedCredits;
    private String enrollmentStatus;
    private Boolean profileCompleted;

    public StudentProfileDTO() {
        // Default constructor
    }

    public StudentProfileDTO(UUID id, UUID userId, String rollNumber, String name, String email, Double intermediateMarks, 
                           String priorQualification, String priorInstitution, Integer age, LocalDate dateOfBirth, 
                           AdmissionType admissionType, Integer entrySemester, Integer transferCredits,
                           UUID admittedProgramId, Double gpa, Integer completedCredits, 
                           String enrollmentStatus, Boolean profileCompleted) {
        this.id = id;
        this.userId = userId;
        this.rollNumber = rollNumber;
        this.name = name;
        this.email = email;
        this.intermediateMarks = intermediateMarks;
        this.priorQualification = priorQualification;
        this.priorInstitution = priorInstitution;
        this.age = age;
        this.dateOfBirth = dateOfBirth;
        this.admissionType = admissionType;
        this.entrySemester = entrySemester;
        this.transferCredits = transferCredits;
        this.admittedProgramId = admittedProgramId;
        this.gpa = gpa;
        this.completedCredits = completedCredits;
        this.enrollmentStatus = enrollmentStatus;
        this.profileCompleted = profileCompleted;
    }

    // Getters and Setters
    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getPriorInstitution() {
        return priorInstitution;
    }

    public void setPriorInstitution(String priorInstitution) {
        this.priorInstitution = priorInstitution;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Double getIntermediateMarks() {
        return intermediateMarks;
    }

    public void setIntermediateMarks(Double intermediateMarks) {
        this.intermediateMarks = intermediateMarks;
    }

    public String getPriorQualification() {
        return priorQualification;
    }

    public void setPriorQualification(String priorQualification) {
        this.priorQualification = priorQualification;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public AdmissionType getAdmissionType() {
        return admissionType;
    }

    public void setAdmissionType(AdmissionType admissionType) {
        this.admissionType = admissionType;
    }

    public Integer getEntrySemester() {
        return entrySemester;
    }

    public void setEntrySemester(Integer entrySemester) {
        this.entrySemester = entrySemester;
    }

    public Integer getTransferCredits() {
        return transferCredits;
    }

    public void setTransferCredits(Integer transferCredits) {
        this.transferCredits = transferCredits;
    }

    public UUID getAdmittedProgramId() {
        return admittedProgramId;
    }

    public void setAdmittedProgramId(UUID admittedProgramId) {
        this.admittedProgramId = admittedProgramId;
    }

    public Double getGpa() {
        return gpa;
    }

    public void setGpa(Double gpa) {
        this.gpa = gpa;
    }

    public Integer getCompletedCredits() {
        return completedCredits;
    }

    public void setCompletedCredits(Integer completedCredits) {
        this.completedCredits = completedCredits;
    }

    public String getEnrollmentStatus() {
        return enrollmentStatus;
    }

    public void setEnrollmentStatus(String enrollmentStatus) {
        this.enrollmentStatus = enrollmentStatus;
    }

    public Boolean isProfileCompleted() {
        return profileCompleted;
    }

    public void setProfileCompleted(Boolean profileCompleted) {
        this.profileCompleted = profileCompleted;
    }
}
