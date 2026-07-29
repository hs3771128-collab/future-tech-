package com.futuretech.student.application.mapper;

import com.futuretech.student.api.dto.StudentCreateRequest;
import com.futuretech.student.api.dto.StudentProfileDTO;
import com.futuretech.student.api.dto.StudentUpdateRequest;
import com.futuretech.student.domain.Student;
import com.futuretech.academics.domain.enums.AdmissionType;

import java.util.UUID;

public final class StudentMapper {

    private StudentMapper() {}

    public static StudentProfileDTO toProfileDTO(Student student) {
        return new StudentProfileDTO(
                student.getId(),
                student.getUserId(),
                student.getRollNumber(),
                student.getName(),
                student.getEmail(),
                student.getIntermediateMarks() != null ? student.getIntermediateMarks().doubleValue() : null,
                student.getPriorQualification(),
                student.getPriorInstitution(),
                student.getAge(),
                student.getDateOfBirth(),
                student.getAdmissionType(),
                student.getEntrySemester(),
                student.getTransferCredits(),
                student.getAdmittedProgramId(),
                student.getGpa(),
                student.getCompletedCredits(),
                null,
                student.isProfileCompleted()
        );
    }

    public static Student toEntity(StudentCreateRequest request) {
        Student student = new Student();
        student.setName(request.name());
        student.setEmail(request.email());
        student.setIntermediateMarks(request.intermediateMarks() != null ? java.math.BigDecimal.valueOf(request.intermediateMarks()) : null);
        student.setPriorQualification(request.priorQualification());
        student.setAge(request.age());
        student.setDateOfBirth(request.dateOfBirth());
        student.setAdmissionType(AdmissionType.valueOf(request.admissionType()));
        student.setEntrySemester(request.entrySemester());
        student.setTransferCredits(request.transferCredits() != null ? request.transferCredits() : 0);
        if (request.admittedProgramId() != null && !request.admittedProgramId().isBlank()) {
            student.setAdmittedProgramId(UUID.fromString(request.admittedProgramId()));
        }
        if (request.userId() != null && !request.userId().isBlank()) {
            student.setUserId(UUID.fromString(request.userId()));
        }
        return student;
    }

    public static Student toEntity(UUID id, StudentUpdateRequest request) {
        Student student = new Student();
        student.setId(id);
        student.setName(request.name());
        student.setEmail(request.email());
        student.setIntermediateMarks(request.intermediateMarks() != null ? java.math.BigDecimal.valueOf(request.intermediateMarks()) : null);
        student.setPriorQualification(request.priorQualification());
        student.setPriorInstitution(request.priorInstitution());
        student.setAge(request.age());
        student.setDateOfBirth(request.dateOfBirth());
        student.setAdmissionType(AdmissionType.valueOf(request.admissionType()));
        student.setEntrySemester(request.entrySemester());
        student.setTransferCredits(request.transferCredits() != null ? request.transferCredits() : 0);
        student.setAdmittedProgramId(request.admittedProgramId());
        return student;
    }
}
