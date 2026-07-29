package com.futuretech.academics.application.mapper;

import com.futuretech.academics.api.dto.*;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.TransferCreditEvaluation;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.student.application.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class AcademicsMapper {

    private static final Logger log = LoggerFactory.getLogger(AcademicsMapper.class);

    private AcademicsMapper() {}

    public static AcademicProgramDTO toProgramDTO(AcademicProgram program, long enrolledCount) {
        Set<AdmissionType> admissionTypes = program.getAllowedAdmissionTypes() != null
                ? program.getAllowedAdmissionTypes()
                : Set.of();
        return new AcademicProgramDTO(
                program.getId(), program.getProgramName(), program.getProgramCode(),
                program.getDescription(), program.getDurationYears(), program.getTotalCredits(),
                program.getProgramFee(), program.isActive(), null, null,
                program.getCreditsPerSemester(), program.getMinCreditsPerSemester(),
                program.getLateEnrollmentFee(), program.getMaxSeats(), program.getMinimumMarks(),
                program.getEnrollmentStartDate(), program.getEnrollmentEndDate(),
                (int) enrolledCount, admissionTypes
        );
    }

    public static AcademicProgram toProgramEntity(AcademicProgramCreateRequest request) {
        AcademicProgram program = new AcademicProgram();
        program.setProgramCode(request.programCode());
        program.setProgramName(request.programName());
        program.setDescription(request.description());
        program.setTotalCredits(request.totalCredits());
        program.setProgramFee(request.programFee());
        program.setDurationYears(request.durationYears());
        program.setActive(request.active());
        program.setCreditsPerSemester(request.creditsPerSemester() != null ? request.creditsPerSemester() : 21);
        program.setMinCreditsPerSemester(request.minCreditsPerSemester() != null ? request.minCreditsPerSemester() : 12);
        program.setLateEnrollmentFee(request.lateEnrollmentFee() != null ? request.lateEnrollmentFee() : BigDecimal.ZERO);
        program.setMaxSeats(request.maxSeats() != null ? request.maxSeats() : 100);
        program.setMinimumMarks(request.minimumMarks() != null ? request.minimumMarks() : BigDecimal.ZERO);
        program.setEnrollmentStartDate(request.enrollmentStartDate());
        program.setEnrollmentEndDate(request.enrollmentEndDate());
        if (request.allowedAdmissionTypes() != null && !request.allowedAdmissionTypes().isEmpty()) {
            program.setAllowedAdmissionTypes(
                    request.allowedAdmissionTypes().stream()
                            .map(s -> AdmissionType.valueOf(s.toUpperCase()))
                            .collect(Collectors.toSet())
            );
        }
        return program;
    }

    public static SubjectDTO toSubjectDTO(Subject subject) {
        String programCode = subject.getProgram() != null ? subject.getProgram().getProgramCode() : null;
        String programName = subject.getProgram() != null ? subject.getProgram().getProgramName() : null;
        return new SubjectDTO(
                subject.getId(), subject.getProgramId(), programCode, programName,
                subject.getSubjectCode(), subject.getSubjectName(),
                subject.getCreditHours(), subject.getSemesterNumber(), subject.isActive()
        );
    }

    public static Subject toSubjectEntity(SubjectCreateRequest request) {
        Subject subject = new Subject();
        subject.setProgramId(request.programId());
        subject.setSubjectCode(request.subjectCode());
        subject.setSubjectName(request.subjectName());
        subject.setCreditHours(request.creditHours());
        subject.setSemesterNumber(request.semesterNumber());
        subject.setActive(request.active());
        return subject;
    }

    public static EnrollmentDTO toEnrollmentDTO(Enrollment enrollment, StudentService studentService,
                                                  AcademicsServiceRef academicsService) {
        Set<UUID> subjectIds = enrollment.getSubjects() != null
                ? enrollment.getSubjects().stream().map(Subject::getId).collect(Collectors.toSet())
                : Set.of();

        String studentName = null;
        String studentRollNumber = null;
        try {
            var student = studentService.getStudentById(enrollment.getStudentId());
            if (student != null) {
                studentName = student.getName();
                studentRollNumber = student.getRollNumber();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve student name in DTO mapping: {}", e.getMessage());
        }

        String programName = null;
        try {
            var program = academicsService.getProgramById(enrollment.getProgramId());
            if (program != null) {
                programName = program.getProgramName();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve program name in DTO mapping: {}", e.getMessage());
        }

        return new EnrollmentDTO(
                enrollment.getId(), enrollment.getStudentId(), enrollment.getProgramId(),
                enrollment.getEntrySemester(), enrollment.getStatus(), enrollment.getAdmissionType(),
                enrollment.getPaymentStatus(), enrollment.getFeeAmount(), enrollment.getPaidAmount(),
                enrollment.getInvoiceNumber(), enrollment.getPaymentReference(), enrollment.getPaymentDate(),
                subjectIds, enrollment.getCreatedAt(), enrollment.getUpdatedAt(),
                enrollment.getPaymentMethod(), enrollment.getTransactionId(), enrollment.getReceiptUrl(),
                enrollment.getPaymentSubmittedAt(), enrollment.getPaymentVerifiedAt(),
                enrollment.getActivatedAt(), enrollment.getVerifiedBy(),
                enrollment.getRejectionReason(), enrollment.getAdminRemarks(),
                studentName, studentRollNumber, programName,
                enrollment.getEntrySemester(), enrollment.getSemesterNumber()
        );
    }

    public static TransferCreditEvaluationDTO toEvaluationDTO(TransferCreditEvaluation eval, String studentName) {
        return TransferCreditEvaluationDTO.from(eval, studentName);
    }

    public interface AcademicsServiceRef {
        AcademicProgram getProgramById(UUID id);
    }
}
