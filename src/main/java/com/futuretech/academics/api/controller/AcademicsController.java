package com.futuretech.academics.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.academics.api.dto.EnrollmentDTO;
import com.futuretech.academics.api.dto.SubjectSelectionRequest;
import com.futuretech.academics.api.dto.AcademicProgramDTO;
import com.futuretech.academics.api.dto.AcademicProgramCreateRequest;
import com.futuretech.academics.api.dto.SubjectDTO;
import com.futuretech.academics.api.dto.SubjectCreateRequest;
import com.futuretech.academics.api.dto.EnrollmentInitiateRequest;
import com.futuretech.academics.api.dto.PaymentRequest;
import com.futuretech.academics.api.dto.EnrollmentStatusUpdateRequest;
import com.futuretech.academics.api.dto.CompleteEnrollmentRequest;
import com.futuretech.academics.api.dto.PaymentSubmissionRequest;
import com.futuretech.academics.api.dto.PaymentVerificationRequest;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/academics")
public class AcademicsController {

    private final AcademicsService academicsService;

    public AcademicsController(AcademicsService academicsService) {
        this.academicsService = academicsService;
    }

    // Academic Program Endpoints
    @PostMapping("/programs")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> createProgram(@Valid @RequestBody AcademicProgramCreateRequest request) {
        AcademicProgram program = mapToProgramEntity(request);
        AcademicProgram saved = academicsService.createProgram(program);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<AcademicProgramDTO>success("Program created successfully", mapToProgramDTO(saved)));
    }

    @GetMapping("/programs/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> getProgramById(@PathVariable UUID id) {
        AcademicProgram program = academicsService.getProgramById(id);
        return ResponseEntity.ok(ApiResponse.<AcademicProgramDTO>success("Program retrieved successfully", mapToProgramDTO(program)));
    }

    @GetMapping("/programs")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<AcademicProgramDTO>>> getAllPrograms() {
        List<AcademicProgram> programs = academicsService.getAllPrograms();
        List<AcademicProgramDTO> dtos = programs.stream().map(this::mapToProgramDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<AcademicProgramDTO>>success("Programs retrieved successfully", dtos));
    }

    @GetMapping("/programs/active")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<AcademicProgramDTO>>> getActivePrograms() {
        List<AcademicProgram> programs = academicsService.getActivePrograms();
        List<AcademicProgramDTO> dtos = programs.stream().map(this::mapToProgramDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<AcademicProgramDTO>>success("Active programs retrieved successfully", dtos));
    }
    
    @PutMapping("/programs/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> updateProgram(
            @PathVariable UUID id,
            @Valid @RequestBody AcademicProgramCreateRequest request) {
        AcademicProgram programDetails = mapToProgramEntity(request);
        AcademicProgram updated = academicsService.updateProgram(id, programDetails);
        return ResponseEntity.ok(ApiResponse.<AcademicProgramDTO>success("Program updated successfully", mapToProgramDTO(updated)));
    }
    
    @DeleteMapping("/programs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteProgram(@PathVariable UUID id) {
        academicsService.deleteProgram(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("Program deleted successfully", null));
    }

    // Subject Endpoints
    @PostMapping("/subjects")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<SubjectDTO>> createSubject(@Valid @RequestBody SubjectCreateRequest request) {
        Subject subject = mapToSubjectEntity(request);
        Subject saved = academicsService.createSubject(subject);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<SubjectDTO>success("Subject created successfully", mapToSubjectDTO(saved)));
    }

    @GetMapping("/subjects/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<SubjectDTO>> getSubjectById(@PathVariable UUID id) {
        Subject subject = academicsService.getSubjectById(id);
        return ResponseEntity.ok(ApiResponse.<SubjectDTO>success("Subject retrieved successfully", mapToSubjectDTO(subject)));
    }

    @GetMapping("/subjects")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getAllSubjects() {
        List<Subject> subjects = academicsService.getAllSubjects();
        List<SubjectDTO> dtos = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<SubjectDTO>>success("Subjects retrieved successfully", dtos));
    }

    @GetMapping("/subjects/semester/{semester}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsBySemester(@PathVariable Integer semester) {
        List<Subject> subjects = academicsService.getSubjectsBySemester(semester);
        List<SubjectDTO> dtos = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<SubjectDTO>>success("Subjects retrieved successfully", dtos));
    }
    
    // NEW: Get subjects by program
    @GetMapping("/subjects/program/{programId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsByProgram(@PathVariable UUID programId) {
        List<Subject> subjects = academicsService.getSubjectsByProgram(programId);
        List<SubjectDTO> dtos = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<SubjectDTO>>success("Subjects retrieved successfully", dtos));
    }
    
    // NEW: Get subjects by program and semester (MAIN ENDPOINT FOR ENROLLMENT)
    @GetMapping("/subjects/program/{programId}/semester/{semester}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsByProgramAndSemester(
            @PathVariable UUID programId,
            @PathVariable Integer semester) {
        List<Subject> subjects = academicsService.getSubjectsByProgramAndSemester(programId, semester);
        List<SubjectDTO> dtos = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<SubjectDTO>>success("Subjects retrieved successfully", dtos));
    }
    
    // NEW: Update subject
    @PutMapping("/subjects/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<SubjectDTO>> updateSubject(
            @PathVariable UUID id,
            @Valid @RequestBody SubjectCreateRequest request) {
        Subject subjectDetails = mapToSubjectEntity(request);
        Subject updated = academicsService.updateSubject(id, subjectDetails);
        return ResponseEntity.ok(ApiResponse.<SubjectDTO>success("Subject updated successfully", mapToSubjectDTO(updated)));
    }
    
    // NEW: Delete subject
    @DeleteMapping("/subjects/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSubject(@PathVariable UUID id) {
        academicsService.deleteSubject(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("Subject deleted successfully", null));
    }

    // Enrollment Endpoints (11-step flow)
    @PostMapping("/enrollments/initiate")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> initiateEnrollment(@Valid @RequestBody EnrollmentInitiateRequest request) {
        Enrollment enrollment = academicsService.initiateEnrollment(
            request.studentId(),
            request.programId(),
            request.entrySemester()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<EnrollmentDTO>success("Enrollment initiated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/select-subjects")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> selectSubjects(@Valid @RequestBody SubjectSelectionRequest request) {
        Enrollment enrollment = academicsService.selectSubjects(request.enrollmentId(), request.subjectIds());
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Subjects selected successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/{enrollmentId}/invoice")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> generateInvoice(@PathVariable UUID enrollmentId) {
        Enrollment enrollment = academicsService.generateInvoice(enrollmentId);
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Invoice generated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/{enrollmentId}/payment")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> submitPayment(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody PaymentRequest request) {
        Enrollment enrollment = academicsService.submitPayment(
            enrollmentId,
            request.amount(),
            request.reference()
        );
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Payment submitted successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/{enrollmentId}/verify-payment")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> verifyPayment(@PathVariable UUID enrollmentId) {
        Enrollment enrollment = academicsService.verifyPayment(enrollmentId);
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Payment verified successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PatchMapping("/enrollments/{enrollmentId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> updateEnrollmentStatus(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody EnrollmentStatusUpdateRequest request) {
        Enrollment enrollment = academicsService.updateEnrollmentStatus(enrollmentId, EnrollmentStatus.valueOf(String.valueOf(request.status())));
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Enrollment status updated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @GetMapping("/enrollments/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> getEnrollmentById(@PathVariable UUID id) {
        Enrollment enrollment = academicsService.getEnrollmentById(id);
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success("Enrollment retrieved successfully", mapToEnrollmentDTO(enrollment)));
    }

    @GetMapping("/enrollments/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getEnrollmentsByStudent(@PathVariable UUID studentId) {
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
        List<EnrollmentDTO> dtos = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<EnrollmentDTO>>success("Enrollments retrieved successfully", dtos));
    }

    @GetMapping("/enrollments/status/{status}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getEnrollmentsByStatus(@PathVariable String status) {
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStatus(EnrollmentStatus.valueOf(status));
        List<EnrollmentDTO> dtos = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<EnrollmentDTO>>success("Enrollments retrieved successfully", dtos));
    }
    
    /**
     * Complete enrollment in a single transaction.
     * This endpoint combines initiation, subject selection, and invoice generation.
     * Designed for student self-enrollment workflow.
     */
    @PostMapping("/enrollments/complete")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> completeEnrollment(
            @Valid @RequestBody CompleteEnrollmentRequest request) {
        Enrollment enrollment = academicsService.completeEnrollment(
            request.studentId(),
            request.programId(),
            request.entrySemester(),
            request.subjectIds(),
            request.admissionType()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<EnrollmentDTO>success(
                    "Enrollment completed successfully. Invoice generated: " + enrollment.getInvoiceNumber(), 
                    mapToEnrollmentDTO(enrollment)));
    }
    
    /**
     * PHASE 2: Student submits payment proof
     * Student uploads receipt and provides payment details
     */
    @PostMapping("/enrollments/{id}/submit-payment")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> submitPaymentProof(
            @PathVariable UUID id,
            @Valid @RequestBody PaymentSubmissionRequest request) {
        Enrollment enrollment = academicsService.submitPaymentProof(
            id,
            request.paymentMethod(),
            request.transactionId(),
            request.receiptUrl()
        );
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success(
            "Payment proof submitted successfully. Awaiting admin verification.", 
            mapToEnrollmentDTO(enrollment)));
    }
    
    /**
     * PHASE 3: Admin verifies payment
     * Admin approves or rejects the payment based on receipt verification
     */
    @PostMapping("/enrollments/{id}/verify-payment")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> verifyPaymentByAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody PaymentVerificationRequest request,
            Authentication authentication) {
        // Get admin user ID from authentication
        UUID adminId = UUID.fromString(authentication.getName());
        
        Enrollment enrollment = academicsService.verifyPaymentByAdmin(
            id,
            request.approved(),
            request.remarks(),
            adminId
        );
        
        String message = request.approved() 
            ? "Payment verified successfully. Enrollment is now active."
            : "Payment rejected. Reason: " + request.remarks();
        
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success(message, mapToEnrollmentDTO(enrollment)));
    }
    
    /**
     * Get all enrollments pending payment verification (for admin dashboard)
     */
    @GetMapping("/enrollments/pending-verification")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getPendingPaymentVerifications() {
        List<Enrollment> enrollments = academicsService.getPendingPaymentVerifications();
        List<EnrollmentDTO> dtos = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<EnrollmentDTO>>success(
            "Pending verifications retrieved successfully", dtos));
    }
    
    /**
     * Get enrollment with full details (for admin review)
     */
    @GetMapping("/enrollments/{id}/details")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> getEnrollmentDetails(@PathVariable UUID id) {
        Enrollment enrollment = academicsService.getEnrollmentWithDetails(id);
        return ResponseEntity.ok(ApiResponse.<EnrollmentDTO>success(
            "Enrollment details retrieved successfully", mapToEnrollmentDTO(enrollment)));
    }

    private AcademicProgramDTO mapToProgramDTO(AcademicProgram program) {
        return new AcademicProgramDTO(
            program.getId(),
            program.getProgramName(),      // programName
            program.getProgramCode(),      // programCode
            program.getDescription(),      // description
            program.getDurationYears(),    // durationYears
            program.getTotalCredits(),     // totalCredits
            program.getProgramFee(),       // programFee
            program.isActive(),            // active
            null,                          // createdAt
            null                           // updatedAt
        );
    }

    private AcademicProgram mapToProgramEntity(AcademicProgramCreateRequest request) {
        AcademicProgram program = new AcademicProgram();
        program.setProgramCode(request.programCode());
        program.setProgramName(request.programName());
        program.setDescription(request.description());
        program.setTotalCredits(request.totalCredits());
        program.setProgramFee(request.programFee());
        program.setDurationYears(request.durationYears());
        program.setActive(request.active());
        return program;
    }

    private SubjectDTO mapToSubjectDTO(Subject subject) {
        String programCode = null;
        String programName = null;
        
        if (subject.getProgram() != null) {
            programCode = subject.getProgram().getProgramCode();
            programName = subject.getProgram().getProgramName();
        }
        
        return new SubjectDTO(
            subject.getId(),
            subject.getProgramId(),
            programCode,
            programName,
            subject.getSubjectCode(),
            subject.getSubjectName(),
            subject.getCreditHours(),
            subject.getSemesterNumber(),
            subject.isActive()
        );
    }

    private Subject mapToSubjectEntity(SubjectCreateRequest request) {
        Subject subject = new Subject();
        subject.setProgramId(request.programId());
        subject.setSubjectCode(request.subjectCode());
        subject.setSubjectName(request.subjectName());
        subject.setCreditHours(request.creditHours());
        subject.setSemesterNumber(request.semesterNumber());
        subject.setActive(request.active());
        return subject;
    }

    private EnrollmentDTO mapToEnrollmentDTO(Enrollment enrollment) {
        Set<UUID> subjectIds = enrollment.getSubjects() != null
            ? enrollment.getSubjects().stream().map(Subject::getId).collect(Collectors.toSet())
            : Set.of();
        
        return new EnrollmentDTO(
            enrollment.getId(),
            enrollment.getStudentId(),
            enrollment.getProgramId(),
            enrollment.getEntrySemester(),
            enrollment.getStatus(),
            enrollment.getAdmissionType(),
            enrollment.getPaymentStatus(),
            enrollment.getFeeAmount(),
            enrollment.getPaidAmount(),
            enrollment.getInvoiceNumber(),
            enrollment.getPaymentReference(),
            enrollment.getPaymentDate(),
            subjectIds,
            enrollment.getCreatedAt(),
            enrollment.getUpdatedAt(),
            // Phase 2 & 3 fields
            enrollment.getPaymentMethod(),
            enrollment.getTransactionId(),
            enrollment.getReceiptUrl(),
            enrollment.getPaymentSubmittedAt(),
            enrollment.getPaymentVerifiedAt(),
            enrollment.getActivatedAt(),
            enrollment.getVerifiedBy(),
            enrollment.getRejectionReason(),
            enrollment.getAdminRemarks()
        );
    }
}
