package com.futuretech.academics.api.controller;

import com.futuretech.academics.domain.TransferCreditEvaluation;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.utils.SecurityUtils;
import com.futuretech.shared.utils.StudentOwnershipChecker;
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
import com.futuretech.academics.api.dto.TransferCreditSubmitRequest;
import com.futuretech.academics.api.dto.TransferCreditApproveRequest;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.api.dto.TransferCreditEvaluationDTO;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.auth.domain.User;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/academics")
public class AcademicsRestController {

    private static final Logger log = LoggerFactory.getLogger(AcademicsRestController.class);
    private final AcademicsService academicsService;
    private final UserRepository userRepository;
    private final StudentService studentService;
    private final StudentOwnershipChecker ownershipChecker;

    public AcademicsRestController(AcademicsService academicsService,
                                UserRepository userRepository,
                                StudentService studentService,
                                StudentOwnershipChecker ownershipChecker) {
        this.academicsService = academicsService;
        this.userRepository = userRepository;
        this.studentService = studentService;
        this.ownershipChecker = ownershipChecker;
    }

    private void checkOwnership(UUID studentId) {
        ownershipChecker.requireOwnership(studentId, "enrollment:approve", "academics:write");
    }

    private void checkOwnership(String studentIdStr) {
        if (studentIdStr == null || studentIdStr.trim().isEmpty()) {
            return;
        }
        try {
            UUID studentId = UUID.fromString(studentIdStr.trim());
            checkOwnership(studentId);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.security.access.AccessDeniedException("Access Denied: Invalid student ID format.");
        }
    }

    private Student resolveCurrentStudent(Authentication authentication) {
        return ownershipChecker.resolveCurrentStudent();
    }

    private void checkEnrollmentOwnership(UUID enrollmentId) {
        if (!SecurityUtils.hasAnyAuthority("enrollment:approve")) {
            Enrollment enrollment = academicsService.getEnrollmentById(enrollmentId);
            checkOwnership(enrollment.getStudentId());
        }
    }

    // Academic Program Endpoints
    @PostMapping("/programs")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> createProgram(@Valid @RequestBody AcademicProgramCreateRequest request) {
        AcademicProgram program = mapToProgramEntity(request);
        AcademicProgram saved = academicsService.createProgram(program);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Program created successfully", mapToProgramDTO(saved)));
    }

    @GetMapping("/programs/{id}")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> getProgramById(@PathVariable UUID id) {
        AcademicProgram program = academicsService.getProgramById(id);
        return ResponseEntity.ok(ApiResponse.success("Program retrieved successfully", mapToProgramDTO(program)));
    }

    @GetMapping("/programs")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<AcademicProgramDTO>>> getAllPrograms() {
        List<AcademicProgram> programs = academicsService.getAllPrograms();
        List<AcademicProgramDTO> dtoList = programs.stream()
            .map(p -> mapToProgramDTO(p, academicsService.getEnrolledCountByProgram(p.getId())))
            .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Programs retrieved successfully", dtoList));
    }

    @GetMapping("/programs/active")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<AcademicProgramDTO>>> getActivePrograms(
            @RequestParam(required = false) String admissionType) {
        AdmissionType type = null;
        if (admissionType != null && !admissionType.isBlank()) {
            try {
                type = AdmissionType.valueOf(admissionType.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Invalid admission type: " + admissionType));
            }
        }
        List<AcademicProgram> programs = academicsService.getActiveProgramsByAdmissionType(type);
        List<AcademicProgramDTO> dtoList = programs.stream()
                .map(p -> mapToProgramDTO(p, academicsService.getEnrolledCountByProgram(p.getId())))
            .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Active programs retrieved successfully", dtoList));
    }
    
    @PutMapping("/programs/{id}")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<AcademicProgramDTO>> updateProgram(
            @PathVariable UUID id,
            @Valid @RequestBody AcademicProgramCreateRequest request) {
        AcademicProgram programDetails = mapToProgramEntity(request);
        AcademicProgram updated = academicsService.updateProgram(id, programDetails);
        return ResponseEntity.ok(ApiResponse.success("Program updated successfully", mapToProgramDTO(updated)));
    }
    
    @DeleteMapping("/programs/{id}")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<Void>> deleteProgram(@PathVariable UUID id) {
        academicsService.deleteProgram(id);
        return ResponseEntity.ok(ApiResponse.success("Program deleted successfully", null));
    }

    // Subject Endpoints
    @PostMapping("/subjects")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<SubjectDTO>> createSubject(@Valid @RequestBody SubjectCreateRequest request) {
        Subject subject = mapToSubjectEntity(request);
        Subject saved = academicsService.createSubject(subject);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Subject created successfully", mapToSubjectDTO(saved)));
    }

    @GetMapping("/subjects/{id}")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<SubjectDTO>> getSubjectById(@PathVariable UUID id) {
        Subject subject = academicsService.getSubjectById(id);
        return ResponseEntity.ok(ApiResponse.success("Subject retrieved successfully", mapToSubjectDTO(subject)));
    }

    @GetMapping("/subjects")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getAllSubjects() {
        List<Subject> subjects = academicsService.getAllSubjects();
        List<SubjectDTO> dtoList = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Subjects retrieved successfully", dtoList));
    }

    @GetMapping("/subjects/semester/{semester}")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsBySemester(@PathVariable Integer semester) {
        List<Subject> subjects = academicsService.getSubjectsBySemester(semester);
        List<SubjectDTO> dtoList = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Subjects retrieved successfully", dtoList));
    }
    
    // NEW: Get subjects by program
    @GetMapping("/subjects/program/{programId}")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsByProgram(@PathVariable UUID programId) {
        List<Subject> subjects = academicsService.getSubjectsByProgram(programId);
        List<SubjectDTO> dtoList = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Subjects retrieved successfully", dtoList));
    }
    
    // NEW: Get subjects by program and semester (MAIN ENDPOINT FOR ENROLLMENT)
    @GetMapping("/subjects/program/{programId}/semester/{semester}")
    @PreAuthorize("hasAuthority('academics:read')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getSubjectsByProgramAndSemester(
            @PathVariable UUID programId,
            @PathVariable Integer semester) {
        List<Subject> subjects = academicsService.getSubjectsByProgramAndSemester(programId, semester);
        List<SubjectDTO> dtoList = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Subjects retrieved successfully", dtoList));
    }
    
    // NEW: Update subject
    @PutMapping("/subjects/{id}")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<SubjectDTO>> updateSubject(
            @PathVariable UUID id,
            @Valid @RequestBody SubjectCreateRequest request) {
        Subject subjectDetails = mapToSubjectEntity(request);
        Subject updated = academicsService.updateSubject(id, subjectDetails);
        return ResponseEntity.ok(ApiResponse.success("Subject updated successfully", mapToSubjectDTO(updated)));
    }
    
    // NEW: Delete subject
    @DeleteMapping("/subjects/{id}")
    @PreAuthorize("hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<Void>> deleteSubject(@PathVariable UUID id) {
        academicsService.deleteSubject(id);
        return ResponseEntity.ok(ApiResponse.success("Subject deleted successfully", null));
    }

    // Enrollment Endpoints (11-step flow)
    @PostMapping("/enrollments/initiate")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> initiateEnrollment(@Valid @RequestBody EnrollmentInitiateRequest request) {
        checkOwnership(request.studentId());
        Enrollment enrollment = academicsService.initiateEnrollment(
            request.studentId(),
            request.programId(),
            request.entrySemester()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Enrollment initiated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/select-subjects")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> selectSubjects(@Valid @RequestBody SubjectSelectionRequest request) {
        checkEnrollmentOwnership(request.enrollmentId());
        Enrollment enrollment = academicsService.selectSubjects(request.enrollmentId(), request.subjectIds());
        return ResponseEntity.ok(ApiResponse.success("Subjects selected successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/{enrollmentId}/invoice")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> generateInvoice(@PathVariable UUID enrollmentId) {
        Enrollment enrollment = academicsService.generateInvoice(enrollmentId);
        return ResponseEntity.ok(ApiResponse.success("Invoice generated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @PostMapping("/enrollments/{enrollmentId}/payment")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> submitPayment(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody PaymentRequest request) {
        checkEnrollmentOwnership(enrollmentId);
        Enrollment enrollment = academicsService.submitPayment(
            enrollmentId,
            request.amount(),
            request.reference()
        );
        return ResponseEntity.ok(ApiResponse.success("Payment submitted successfully", mapToEnrollmentDTO(enrollment)));
    }
    @PatchMapping("/enrollments/{enrollmentId}/status")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> updateEnrollmentStatus(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody EnrollmentStatusUpdateRequest request) {
        Enrollment enrollment = academicsService.updateEnrollmentStatus(enrollmentId, request.status());
        return ResponseEntity.ok(ApiResponse.success("Enrollment status updated successfully", mapToEnrollmentDTO(enrollment)));
    }

    @GetMapping("/enrollments/{id}")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> getEnrollmentById(@PathVariable UUID id) {
        checkEnrollmentOwnership(id);
        Enrollment enrollment = academicsService.getEnrollmentById(id);
        return ResponseEntity.ok(ApiResponse.success("Enrollment retrieved successfully", mapToEnrollmentDTO(enrollment)));
    }

    @GetMapping("/enrollments/student/{studentId}")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getEnrollmentsByStudent(@PathVariable UUID studentId) {
        checkOwnership(studentId);
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
        List<EnrollmentDTO> dtoList = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Enrollments retrieved successfully", dtoList));
    }

    @GetMapping("/enrollments/status/{status}")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getEnrollmentsByStatus(@PathVariable String status) {
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStatus(EnrollmentStatus.valueOf(status));
        List<EnrollmentDTO> dtoList = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Enrollments retrieved successfully", dtoList));
    }

    /**
     * Complete enrollment in a single transaction.
     * This endpoint combines initiation, subject selection, and invoice generation.
     * Designed for student self-enrollment workflow.
     */
    @PostMapping("/enrollments/complete")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> completeEnrollment(
            @Valid @RequestBody CompleteEnrollmentRequest request) {
        checkOwnership(request.studentId());
        Enrollment enrollment = academicsService.completeEnrollment(
            request.studentId(),
            request.programId(),
            request.entrySemester(),
            request.subjectIds(),
            request.admissionType()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                    "Enrollment completed successfully. Invoice generated: " + enrollment.getInvoiceNumber(), 
                    mapToEnrollmentDTO(enrollment)));
    }
    
    @PostMapping("/enrollments/{id}/submit-payment")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> submitPaymentProof(
            @PathVariable UUID id,
            @Valid @RequestBody PaymentSubmissionRequest request) {
        checkEnrollmentOwnership(id);
        Enrollment enrollment = academicsService.submitPaymentProof(
            id,
            request.paymentMethod(),
            request.transactionId(),
            request.receiptUrl()
        );
        return ResponseEntity.ok(ApiResponse.success(
            "Payment proof submitted successfully. Awaiting admin verification.", 
            mapToEnrollmentDTO(enrollment)));
    }
    
    @PostMapping("/enrollments/{id}/verify-payment")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> verifyPaymentByAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody PaymentVerificationRequest request,
            Authentication authentication) {
        // Get admin user ID from database using their authenticated email address
        String email = authentication.getName();
        User adminUser = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("Admin user not found with email: " + email));
        UUID adminId = adminUser.getId();
        
        Enrollment enrollment = academicsService.verifyPaymentByAdmin(
            id,
            request.approved(),
            request.remarks(),
            adminId
        );
        
        String message = request.approved() 
            ? "Payment verified successfully. Enrollment is now active."
            : "Payment rejected. Reason: " + request.remarks();
        
        return ResponseEntity.ok(ApiResponse.success(message, mapToEnrollmentDTO(enrollment)));
    }
    
    @GetMapping("/enrollments/pending-verification")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getPendingPaymentVerifications() {
        List<Enrollment> enrollments = academicsService.getPendingPaymentVerifications();
        List<EnrollmentDTO> dtoList = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(
            "Pending verifications retrieved successfully", dtoList));
    }
    
    @GetMapping("/enrollments/pending-payment")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getPendingPaymentEnrollments() {
        List<Enrollment> enrollments = academicsService.getPendingPaymentEnrollments();
        List<EnrollmentDTO> dtoList = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(
            "Pending payment enrollments retrieved successfully", dtoList));
    }
    
    @PostMapping("/enrollments/{id}/payment-proof")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> simulatePaymentProof(@PathVariable UUID id) {
        Enrollment enrollment = academicsService.submitPaymentProof(
            id, "CASH_DEPOSIT", "ADMIN-SIMULATED-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), "ADMIN_SIMULATED");
        return ResponseEntity.ok(ApiResponse.success(
            "Payment proof simulated successfully. Enrollment moved to pending verification.", 
            mapToEnrollmentDTO(enrollment)));
    }
    
    @GetMapping("/enrollments/{id}/details")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> getEnrollmentDetails(@PathVariable UUID id) {
        Enrollment enrollment = academicsService.getEnrollmentWithDetails(id);
        return ResponseEntity.ok(ApiResponse.success(
            "Enrollment details retrieved successfully", mapToEnrollmentDTO(enrollment)));
    }

    // -------------------------------------------------------------------------
    // Semester Registration Endpoints (subsequent semesters after promotion)
    // -------------------------------------------------------------------------

    @GetMapping("/my-enrollments")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<List<EnrollmentDTO>>> getMyEnrollments(Authentication authentication) {
        Student student = resolveCurrentStudent(authentication);
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(student.getId());
        List<EnrollmentDTO> dtoList = enrollments.stream().map(this::mapToEnrollmentDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Enrollments retrieved", dtoList));
    }

    @GetMapping("/next-semester/subjects")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<List<SubjectDTO>>> getNextSemesterSubjects(Authentication authentication) {
        Student student = resolveCurrentStudent(authentication);
        try {
            List<Subject> subjects = academicsService.getNextSemesterSubjects(student.getId());
            List<SubjectDTO> dtoList = subjects.stream().map(this::mapToSubjectDTO).collect(Collectors.toList());
            return ResponseEntity.ok(ApiResponse.success("Next semester subjects retrieved", dtoList));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(ApiResponse.success(e.getMessage(), List.of()));
        }
    }

    @GetMapping("/next-semester/pending-enrollment")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> getPendingSemesterEnrollment(Authentication authentication) {
        Student student = resolveCurrentStudent(authentication);
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(student.getId());
        Integer currentSem = student.getCurrentSemester();
        if (currentSem == null) {
            return ResponseEntity.ok(ApiResponse.success("No pending enrollment", null));
        }
        Enrollment pending = enrollments.stream()
            .filter(e -> e.getEntrySemester() != null && e.getEntrySemester().equals(currentSem)
                && (e.getStatus() == EnrollmentStatus.INITIATED || e.getStatus() == EnrollmentStatus.SUBJECTS_CONFIRMED
                    || e.getStatus() == EnrollmentStatus.INVOICE_GENERATED))
            .findFirst().orElse(null);
        if (pending == null) {
            return ResponseEntity.ok(ApiResponse.success("No pending enrollment", null));
        }
        return ResponseEntity.ok(ApiResponse.success("Pending semester enrollment", mapToEnrollmentDTO(pending)));
    }

    @GetMapping("/next-semester/status")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<?>> getNextSemesterStatus(Authentication authentication) {
        Student student = resolveCurrentStudent(authentication);
        Integer currentSem = student.getCurrentSemester();
        if (currentSem == null) {
            return ResponseEntity.ok(ApiResponse.success("Not available", java.util.Map.of("available", false, "reason", "No current semester")));
        }
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(student.getId());
        boolean hasActiveEnrollment = enrollments.stream()
            .anyMatch(e -> e.getEntrySemester() != null && e.getEntrySemester().equals(currentSem - 1)
                && e.getStatus() == EnrollmentStatus.ACTIVE);
        boolean alreadyRegistered = enrollments.stream()
            .anyMatch(e -> e.getEntrySemester() != null && e.getEntrySemester().equals(currentSem)
                && (e.getStatus() == EnrollmentStatus.SUBJECTS_CONFIRMED
                    || e.getStatus() == EnrollmentStatus.INVOICE_GENERATED
                    || e.getStatus() == EnrollmentStatus.PAYMENT_SUBMITTED
                    || e.getStatus() == EnrollmentStatus.PAYMENT_VERIFIED
                    || e.getStatus() == EnrollmentStatus.ACTIVE));
        boolean hasPending = enrollments.stream()
            .anyMatch(e -> e.getEntrySemester() != null && e.getEntrySemester().equals(currentSem)
                && e.getStatus() == EnrollmentStatus.INITIATED);
        java.util.Map<String, Object> status = new java.util.HashMap<>();
        status.put("available", hasPending);
        status.put("alreadyRegistered", alreadyRegistered);
        status.put("currentSemester", currentSem);
        status.put("hasActivePrevious", hasActiveEnrollment);
        return ResponseEntity.ok(ApiResponse.success("Next semester status", status));
    }

    @PostMapping("/next-semester/register")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<EnrollmentDTO>> registerNextSemester(
            @Valid @RequestBody SemesterRegistrationRequest request, Authentication authentication) {
        Student student = resolveCurrentStudent(authentication);
        Enrollment enrollment = academicsService.registerNextSemester(request.enrollmentId(), request.subjectIds());
        return ResponseEntity.ok(ApiResponse.success("Semester registration confirmed. Invoice generated.", mapToEnrollmentDTO(enrollment)));
    }

    public static record SemesterRegistrationRequest(UUID enrollmentId, Set<UUID> subjectIds) {}

    // -------------------------------------------------------------------------
    // Transfer Credit Endpoints
    // -------------------------------------------------------------------------

    @PostMapping("/transfer-credits")
    @PreAuthorize("hasAuthority('enrollment:write')")
    public ResponseEntity<ApiResponse<TransferCreditEvaluationDTO>> submitTransferCredits(
            @Valid @RequestBody TransferCreditSubmitRequest request) {
        checkOwnership(request.studentId());
        UUID studentId = UUID.fromString(request.studentId().trim());
        TransferCreditEvaluation evaluation = academicsService.submitTransferCredits(
            studentId, request.priorInstitution(), request.totalCreditsClaimed(), request.transcriptFileUrl());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Transfer credits submitted for evaluation", toEvaluationDTO(evaluation)));
    }

    @GetMapping("/transfer-credits/student/{studentId}")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public ResponseEntity<ApiResponse<List<TransferCreditEvaluationDTO>>> getTransferCreditsByStudent(
            @PathVariable UUID studentId) {
        checkOwnership(studentId);
        List<TransferCreditEvaluation> evaluations = academicsService.getTransferCreditsByStudent(studentId);
        List<TransferCreditEvaluationDTO> dtos = evaluations.stream()
                .map(this::toEvaluationDTO)
                .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Transfer evaluations retrieved successfully", dtos));
    }

    @GetMapping("/transfer-credits/pending")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<List<TransferCreditEvaluationDTO>>> getPendingTransferEvaluations() {
        List<TransferCreditEvaluation> evaluations = academicsService.getPendingTransferEvaluations();
        List<TransferCreditEvaluationDTO> dtos = evaluations.stream()
                .map(this::toEvaluationDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Pending evaluations retrieved successfully", dtos));
    }

    @GetMapping("/transfer-credits/{id}")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public ResponseEntity<ApiResponse<TransferCreditEvaluationDTO>> getTransferCreditById(@PathVariable UUID id) {
        TransferCreditEvaluation evaluation = academicsService.getTransferCreditById(id);
        return ResponseEntity.ok(ApiResponse.success("Transfer evaluation retrieved successfully", toEvaluationDTO(evaluation)));
    }

    @PostMapping("/transfer-credits/{id}/approve")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<TransferCreditEvaluationDTO>> approveTransferCredits(
            @PathVariable UUID id,
            @Valid @RequestBody TransferCreditApproveRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        User adminUser = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("Admin user not found with email: " + email));
        UUID adminId = adminUser.getId();

        TransferCreditEvaluation evaluation = academicsService.approveTransferCredits(
            id, adminId, request.approvedCredits(), request.remarks());
        return ResponseEntity.ok(ApiResponse.success(
            "Transfer credits approved. Approved credits: " + request.approvedCredits(), toEvaluationDTO(evaluation)));
    }

    @PostMapping("/transfer-credits/{id}/reject")
    @PreAuthorize("hasAuthority('enrollment:approve')")
    public ResponseEntity<ApiResponse<TransferCreditEvaluationDTO>> rejectTransferCredits(
            @PathVariable UUID id,
            @Valid @RequestBody TransferCreditApproveRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        User adminUser = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("Admin user not found with email: " + email));
        UUID adminId = adminUser.getId();

        TransferCreditEvaluation evaluation = academicsService.rejectTransferCredits(
            id, adminId, request.remarks());
        return ResponseEntity.ok(ApiResponse.success("Transfer credits rejected", toEvaluationDTO(evaluation)));
    }

    private TransferCreditEvaluationDTO toEvaluationDTO(TransferCreditEvaluation eval) {
        String studentName = null;
        try {
            Student student = studentService.getStudentById(eval.getStudentId());
            if (student != null) {
                studentName = student.getName();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve student name for evaluation {}", eval.getId());
        }
        return TransferCreditEvaluationDTO.from(eval, studentName);
    }

    private AcademicProgramDTO mapToProgramDTO(AcademicProgram program, long enrolledCount) {
        Set<AdmissionType> admissionTypes = program.getAllowedAdmissionTypes() != null
                ? program.getAllowedAdmissionTypes()
                : Set.of();
        return new AcademicProgramDTO(
            program.getId(),
            program.getProgramName(),
            program.getProgramCode(),
            program.getDescription(),
            program.getDurationYears(),
            program.getTotalCredits(),
            program.getProgramFee(),
            program.isActive(),
            null,
            null,
            program.getCreditsPerSemester(),
            program.getMinCreditsPerSemester(),
            program.getLateEnrollmentFee(),
            program.getMaxSeats(),
            program.getMinimumMarks(),
            program.getEnrollmentStartDate(),
            program.getEnrollmentEndDate(),
            (int) enrolledCount,
            admissionTypes
        );
    }

    // Overloaded for callers that already have an enrolledCount or don't need it
    private AcademicProgramDTO mapToProgramDTO(AcademicProgram program) {
        return mapToProgramDTO(program, 0);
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
        // New fields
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
        
        String studentName = null;
        String studentRollNumber = null;
        try {
            Student student = studentService.getStudentById(enrollment.getStudentId());
            if (student != null) {
                studentName = student.getName();
                studentRollNumber = student.getRollNumber();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve student name in DTO mapping: {}", e.getMessage());
        }

        String programName = null;
        try {
            AcademicProgram program = academicsService.getProgramById(enrollment.getProgramId());
            if (program != null) {
                programName = program.getProgramName();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve program name in DTO mapping: {}", e.getMessage());
        }
        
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
            enrollment.getPaymentMethod(),
            enrollment.getTransactionId(),
            enrollment.getReceiptUrl(),
            enrollment.getPaymentSubmittedAt(),
            enrollment.getPaymentVerifiedAt(),
            enrollment.getActivatedAt(),
            enrollment.getVerifiedBy(),
            enrollment.getRejectionReason(),
            enrollment.getAdminRemarks(),
            studentName,
            studentRollNumber,
            programName,
            enrollment.getCurrentStep(),
            enrollment.getSemesterNumber()
        );
    }
}
