package com.futuretech.academics.application;

import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import com.futuretech.academics.domain.TransferCreditEvaluation;
import com.futuretech.academics.infrastructure.persistence.AcademicProgramRepository;
import com.futuretech.academics.infrastructure.persistence.EnrollmentRepository;
import com.futuretech.academics.infrastructure.persistence.SubjectRepository;
import com.futuretech.academics.infrastructure.persistence.TransferCreditEvaluationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AcademicsService {

    private final AcademicProgramRepository programRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TransferCreditEvaluationRepository transferCreditEvaluationRepository;

    public AcademicsService(AcademicProgramRepository programRepository,
                            SubjectRepository subjectRepository,
                            EnrollmentRepository enrollmentRepository,
                            TransferCreditEvaluationRepository transferCreditEvaluationRepository) {
        this.programRepository = programRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.transferCreditEvaluationRepository = transferCreditEvaluationRepository;
    }
    

    private UUID convertToUUID(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID cannot be null or empty");
        }
        try {
            return UUID.fromString(id.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID format: " + id);
        }
    }
    
    /**
     * Helper method to resolve program ID - handles both UUID and program codes
     */
    private UUID resolveProgramId(String programIdOrCode) {
        // Try UUID first
        try {
            return convertToUUID(programIdOrCode);
        } catch (IllegalArgumentException e) {
            // If not UUID, try program code lookup
            AcademicProgram program = programRepository.findByProgramCode(programIdOrCode.trim())
                    .orElseThrow(() -> new IllegalArgumentException("Program not found with code: " + programIdOrCode));
            return program.getId();
        }
    }

    // Academic Program Operations
    public AcademicProgram createProgram(AcademicProgram program) {
        return programRepository.save(program);
    }

    public AcademicProgram getProgramById(UUID id) {
        return programRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Program not found: " + id));
    }

    public List<AcademicProgram> getAllPrograms() {
        return programRepository.findAll();
    }

    public List<AcademicProgram> getActivePrograms() {
        return programRepository.findByActiveTrue();
    }

    public AcademicProgram updateProgram(UUID id, AcademicProgram programDetails) {
        AcademicProgram program = getProgramById(id);
        program.setProgramCode(programDetails.getProgramCode());
        program.setProgramName(programDetails.getProgramName());
        program.setTotalCredits(programDetails.getTotalCredits());
        program.setProgramFee(programDetails.getProgramFee());
        program.setDurationYears(programDetails.getDurationYears());
        program.setActive(programDetails.isActive());
        return programRepository.save(program);
    }
    
    public void deleteProgram(UUID id) {
        AcademicProgram program = getProgramById(id);
        programRepository.delete(program);
    }

    // Subject Operations
    public Subject createSubject(Subject subject) {
        return subjectRepository.save(subject);
    }

    public Subject getSubjectById(UUID id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + id));
    }

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public List<Subject> getSubjectsBySemester(Integer semester) {
        return subjectRepository.findBySemesterNumber(semester);
    }
    
    // NEW: Program-specific subject methods
    public List<Subject> getSubjectsByProgram(UUID programId) {
        return subjectRepository.findByProgramIdAndActiveTrue(programId);
    }
    
    public List<Subject> getSubjectsByProgramAndSemester(UUID programId, Integer semester) {
        return subjectRepository.findByProgramIdAndSemesterNumberAndActiveTrue(programId, semester);
    }
    
    public Subject updateSubject(UUID id, Subject subjectDetails) {
        Subject subject = getSubjectById(id);
        subject.setProgramId(subjectDetails.getProgramId());
        subject.setSubjectCode(subjectDetails.getSubjectCode());
        subject.setSubjectName(subjectDetails.getSubjectName());
        subject.setCreditHours(subjectDetails.getCreditHours());
        subject.setSemesterNumber(subjectDetails.getSemesterNumber());
        subject.setActive(subjectDetails.isActive());
        return subjectRepository.save(subject);
    }
    
    public void deleteSubject(UUID id) {
        Subject subject = getSubjectById(id);
        subjectRepository.delete(subject);
    }

    @SuppressWarnings("unused")
    public List<Subject> getActiveSubjects() {
        return subjectRepository.findByActiveTrue();
    }

    // Enrollment Operations (11-step flow)
    public Enrollment initiateEnrollment(String studentId, String programId, Integer entrySemester) {
        UUID resolvedStudentId = convertToUUID(studentId);
        UUID resolvedProgramId = resolveProgramId(programId);
        AcademicProgram program = getProgramById(resolvedProgramId);
        
        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(resolvedStudentId);
        enrollment.setProgramId(resolvedProgramId);
        enrollment.setEntrySemester(entrySemester);
        enrollment.setStatus(EnrollmentStatus.INITIATED);
        enrollment.setAdmissionType(AdmissionType.REGULAR);
        enrollment.setPaymentStatus("PENDING");
        enrollment.setFeeAmount(program.getProgramFee());
        enrollment.setPaidAmount(BigDecimal.ZERO);
        enrollment.setCreatedAt(LocalDateTime.now());
        
        return enrollmentRepository.save(enrollment);
    }

public Enrollment selectSubjects(UUID enrollmentId, Set<UUID> subjectIds) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));

        AcademicProgram program = getProgramById(enrollment.getProgramId());
        int requiredCredits = program.getCreditsPerSemester() != null ? program.getCreditsPerSemester() : 21;
        int minCredits = requiredCredits - 3;
        int maxCredits = requiredCredits + 3;

        int totalCredits = subjectIds.stream()
                .mapToInt(subjectId -> subjectRepository.findById(subjectId)
                        .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId))
                        .getCreditHours())
                .sum();

        if (totalCredits < minCredits || totalCredits > maxCredits) {
            throw new IllegalArgumentException(
                "Total credits must be between " + minCredits + " and " + maxCredits +
                ". Current: " + totalCredits + ". Please adjust your subject selection.");
        }

        // CRITICAL: Use HashSet instead of Set.copyOf() to create a MUTABLE collection
        // Hibernate needs to modify the collection during merge operations
        Set<Subject> subjects = new HashSet<>(subjectRepository.findAllById(subjectIds));
        enrollment.setSubjects(subjects);
        enrollment.setStatus(EnrollmentStatus.SUBJECTS_CONFIRMED);

        return enrollmentRepository.save(enrollment);
    }

    public Enrollment generateInvoice(UUID enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        enrollment.setInvoiceNumber("INV-" + System.currentTimeMillis());
        enrollment.setStatus(EnrollmentStatus.INVOICE_GENERATED);
        
        return enrollmentRepository.save(enrollment);
    }

    public Enrollment submitPayment(UUID enrollmentId, BigDecimal amount, String reference) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        enrollment.setPaidAmount(amount);
        enrollment.setPaymentReference(reference);
        enrollment.setPaymentDate(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.PAYMENT_SUBMITTED);
        
        return enrollmentRepository.save(enrollment);
    }

    public Enrollment verifyPayment(UUID enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        enrollment.setPaymentStatus("PAID");
        enrollment.setStatus(EnrollmentStatus.PAYMENT_VERIFIED);
        
        return enrollmentRepository.save(enrollment);
    }

    public Enrollment updateEnrollmentStatus(UUID enrollmentId, EnrollmentStatus status) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        enrollment.setStatus(status);
        
        return enrollmentRepository.save(enrollment);
    }

    public Enrollment getEnrollmentById(UUID id) {
        return enrollmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
    }

    public List<Enrollment> getEnrollmentsByStudent(UUID studentId) {
        return enrollmentRepository.findByStudentId(studentId);
    }

    public List<Enrollment> getEnrollmentsByStatus(EnrollmentStatus status) {
        return enrollmentRepository.findByStatus(status);
    }
    
    /**
     * Complete enrollment in a single transaction with full validation.
     * This method combines initiation, eligibility checking, subject selection, and invoice generation.
     * 
     * @param studentId Student UUID or ID string
     * @param programId Program UUID or program code
     * @param entrySemester Entry semester (1-8)
     * @param subjectIds Set of subject UUIDs
     * @param admissionType Admission type (optional, defaults to REGULAR)
     * @return Completed enrollment with invoice generated
     */
    public Enrollment completeEnrollment(String studentId, String programId, Integer entrySemester, 
                                        Set<UUID> subjectIds, String admissionType) {
        // Step 1: Validate and resolve IDs
        UUID resolvedStudentId = convertToUUID(studentId);
        UUID resolvedProgramId = resolveProgramId(programId);
        AcademicProgram program = getProgramById(resolvedProgramId);
        
        // Step 2: Check eligibility
        checkEligibility(resolvedStudentId, program, entrySemester);
        
        // Step 3: Validate subjects
        if (subjectIds == null || subjectIds.isEmpty()) {
            throw new IllegalArgumentException("At least one subject must be selected");
        }
        
        // Validate all subjects exist and calculate total credits
        int totalCredits = 0;
        for (UUID subjectId : subjectIds) {
            Subject subject = subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));
            
            // Validate subject belongs to the selected program
            if (!subject.getProgramId().equals(resolvedProgramId)) {
                throw new IllegalArgumentException(
                    "Subject " + subject.getSubjectName() + " does not belong to the selected program");
            }
            
            // Validate subject is for the correct semester
            if (subject.getSemesterNumber() != entrySemester) {
                throw new IllegalArgumentException(
                    "Subject " + subject.getSubjectName() + " is not for semester " + entrySemester);
            }
            
            totalCredits += subject.getCreditHours();
        }
        
        // Validate total credits (flexible based on program configuration)
        int requiredCredits = program.getCreditsPerSemester() != null ? program.getCreditsPerSemester() : 21;
        int minCredits = requiredCredits - 3; // Allow 3 credit variance
        int maxCredits = requiredCredits + 3;
        
        if (totalCredits < minCredits || totalCredits > maxCredits) {
            throw new IllegalArgumentException(
                "Total credits must be between " + minCredits + " and " + maxCredits + 
                ". Current total: " + totalCredits + ". Please adjust your subject selection.");
        }
        
        // Step 4: Create enrollment
        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(resolvedStudentId);
        enrollment.setProgramId(resolvedProgramId);
        enrollment.setEntrySemester(entrySemester);
        enrollment.setStatus(EnrollmentStatus.INITIATED);
        
        // Set admission type
        if (admissionType != null && !admissionType.isBlank()) {
            try {
                enrollment.setAdmissionType(AdmissionType.valueOf(admissionType.toUpperCase()));
            } catch (IllegalArgumentException e) {
                enrollment.setAdmissionType(AdmissionType.REGULAR);
            }
        } else {
            enrollment.setAdmissionType(AdmissionType.REGULAR);
        }
        
        enrollment.setPaymentStatus("PENDING");
        enrollment.setFeeAmount(program.getProgramFee());
        enrollment.setPaidAmount(BigDecimal.ZERO);
        enrollment.setCreatedAt(LocalDateTime.now());
        
        // Save enrollment first to get ID
        enrollment = enrollmentRepository.save(enrollment);
        
        // Step 5: Mark eligibility as verified
        enrollment.setStatus(EnrollmentStatus.ELIGIBILITY_VERIFIED);
        enrollment.setEligibilityCheckedAt(LocalDateTime.now());
        enrollment = enrollmentRepository.save(enrollment);
        
        // Step 6: Add subjects to enrollment
        // CRITICAL: Use HashSet instead of Set.copyOf() to create a MUTABLE collection
        // Hibernate needs to modify the collection during merge operations
        Set<Subject> subjects = new HashSet<>(subjectRepository.findAllById(subjectIds));
        enrollment.setSubjects(subjects);
        enrollment.setStatus(EnrollmentStatus.SUBJECTS_CONFIRMED);
        enrollment.setSubjectsConfirmedAt(LocalDateTime.now());
        enrollment = enrollmentRepository.save(enrollment);
        
        // Step 7: Generate invoice
        enrollment.setInvoiceNumber("INV-" + System.currentTimeMillis());
        enrollment.setStatus(EnrollmentStatus.INVOICE_GENERATED);
        enrollment.setInvoiceGeneratedAt(LocalDateTime.now());
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Check if student is eligible for enrollment in the program
     * @param studentId Student UUID
     * @param program Academic program
     * @param entrySemester Entry semester (reserved for future use)
     */
    @SuppressWarnings("unused")
    private void checkEligibility(UUID studentId, AcademicProgram program, Integer entrySemester) {
        // Check 1: Check if student already has an active enrollment in this program
        boolean alreadyEnrolled = enrollmentRepository.existsByStudentIdAndProgramIdAndStatus(
            studentId, program.getId(), EnrollmentStatus.ACTIVE
        );
        if (alreadyEnrolled) {
            throw new IllegalArgumentException(
                "You are already enrolled in " + program.getProgramName() + ". " +
                "Cannot enroll in the same program twice."
            );
        }
        
        // Check 2: Check if there's a pending enrollment
        boolean hasPendingEnrollment = enrollmentRepository.existsByStudentIdAndProgramIdAndStatusIn(
            studentId, program.getId(), 
            List.of(EnrollmentStatus.INITIATED, EnrollmentStatus.ELIGIBILITY_VERIFIED, 
                   EnrollmentStatus.SUBJECTS_CONFIRMED, EnrollmentStatus.INVOICE_GENERATED,
                   EnrollmentStatus.PAYMENT_SUBMITTED, EnrollmentStatus.PAYMENT_VERIFIED)
        );
        if (hasPendingEnrollment) {
            throw new IllegalArgumentException(
                "You have a pending enrollment in " + program.getProgramName() + ". " +
                "Please complete or cancel it before starting a new enrollment."
            );
        }
        
        // Check 3: Seat availability (if max seats is configured)
        if (program.getMaxSeats() != null && program.getMaxSeats() > 0) {
            long enrolledCount = enrollmentRepository.countByProgramIdAndStatus(
                program.getId(), EnrollmentStatus.ACTIVE
            );
            if (enrolledCount >= program.getMaxSeats()) {
                throw new IllegalArgumentException(
                    program.getProgramName() + " is full. " +
                    "Maximum seats: " + program.getMaxSeats() + ". " +
                    "Currently enrolled: " + enrolledCount + ". " +
                    "No seats available."
                );
            }
        }
        
        // Check 4: Enrollment period (if configured)
        LocalDate today = LocalDate.now();
        if (program.getEnrollmentStartDate() != null && today.isBefore(program.getEnrollmentStartDate())) {
            throw new IllegalArgumentException(
                "Enrollment for " + program.getProgramName() + " has not started yet. " +
                "Enrollment starts on: " + program.getEnrollmentStartDate()
            );
        }
        if (program.getEnrollmentEndDate() != null && today.isAfter(program.getEnrollmentEndDate())) {
            throw new IllegalArgumentException(
                "Enrollment for " + program.getProgramName() + " has ended. " +
                "Enrollment ended on: " + program.getEnrollmentEndDate()
            );
        }
        
        // All checks passed
    }

    /**
     * PHASE 2: Student submits payment proof
     * Student uploads receipt and provides payment details
     */
    public Enrollment submitPaymentProof(UUID enrollmentId, String paymentMethod, 
                                        String transactionId, String receiptUrl) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        // Validate enrollment status
        if (enrollment.getStatus() != EnrollmentStatus.INVOICE_GENERATED) {
            throw new IllegalStateException(
                "Payment can only be submitted for enrollments with INVOICE_GENERATED status. " +
                "Current status: " + enrollment.getStatus());
        }
        
        // Update payment details
        enrollment.setPaymentMethod(paymentMethod);
        enrollment.setTransactionId(transactionId);
        enrollment.setReceiptUrl(receiptUrl);
        enrollment.setStatus(EnrollmentStatus.PAYMENT_SUBMITTED);
        enrollment.setPaymentSubmittedAt(LocalDateTime.now());
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * PHASE 3: Admin verifies payment
     * Admin approves or rejects the payment based on receipt verification
     */
    public Enrollment verifyPaymentByAdmin(UUID enrollmentId, boolean approved, 
                                          String remarks, UUID adminId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        // Validate enrollment status
        if (enrollment.getStatus() != EnrollmentStatus.PAYMENT_SUBMITTED) {
            throw new IllegalStateException(
                "Payment can only be verified for enrollments with PAYMENT_SUBMITTED status. " +
                "Current status: " + enrollment.getStatus());
        }
        
        if (approved) {
            // Approve payment
            enrollment.setStatus(EnrollmentStatus.PAYMENT_VERIFIED);
            enrollment.setPaymentVerifiedAt(LocalDateTime.now());
            enrollment.setPaymentStatus("PAID");
            enrollment.setPaidAmount(enrollment.getFeeAmount());
            enrollment.setPaymentDate(LocalDate.now());
            
            // Activate enrollment
            enrollment.setStatus(EnrollmentStatus.ACTIVE);
            enrollment.setActivatedAt(LocalDateTime.now());
        } else {
            // Reject payment
            enrollment.setStatus(EnrollmentStatus.REJECTED);
            enrollment.setRejectionReason(remarks);
        }
        
        // Set admin tracking
        enrollment.setVerifiedBy(adminId);
        enrollment.setAdminRemarks(remarks);
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Get all enrollments pending payment verification
     */
    public List<Enrollment> getPendingPaymentVerifications() {
        return enrollmentRepository.findByStatus(EnrollmentStatus.PAYMENT_SUBMITTED);
    }
    
    /**
     * Get enrollment with full details including subjects
     */
    public Enrollment getEnrollmentWithDetails(UUID enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        
        // Force load subjects (if lazy loaded)
        if (enrollment.getSubjects() != null) {
            enrollment.getSubjects().size();
        }
        
        return enrollment;
    }

    public List<UUID> getEnrolledStudentIdsBySubjectId(UUID subjectId) {
        List<Enrollment> allEnrollments = enrollmentRepository.findAll();
        return allEnrollments.stream()
                .filter(e -> e.getSubjects() != null && e.getSubjects().stream().anyMatch(s -> s.getId().equals(subjectId)))
                .map(Enrollment::getStudentId)
                .distinct()
                .collect(Collectors.toList());
    }

    public Enrollment createSemesterEnrollment(UUID studentId, UUID programId, int semester, BigDecimal fee, AdmissionType type) {
        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(studentId);
        enrollment.setProgramId(programId);
        enrollment.setEntrySemester(semester);
        enrollment.setStatus(EnrollmentStatus.INITIATED);
        enrollment.setAdmissionType(type);
        enrollment.setPaymentStatus("PENDING");
        enrollment.setFeeAmount(fee);
        enrollment.setPaidAmount(BigDecimal.ZERO);
        enrollment.setCreatedAt(LocalDateTime.now());
        return enrollmentRepository.save(enrollment);
    }

    public void approveSemesterPayment(UUID enrollmentId, UUID approvedBy) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + enrollmentId));
        enrollment.setPaymentStatus("PAID");
        enrollment.setStatus(EnrollmentStatus.PAYMENT_VERIFIED);
        enrollment.setVerifiedBy(approvedBy);
        enrollment.setPaymentVerifiedAt(LocalDateTime.now());
        enrollmentRepository.save(enrollment);
    }

    public long getEnrolledCountByProgram(UUID programId) {
        return enrollmentRepository.countByProgramIdAndStatus(programId, EnrollmentStatus.ACTIVE);
    }

    public List<AcademicProgram> getActiveProgramsByAdmissionType(AdmissionType type) {
        List<AcademicProgram> activePrograms = programRepository.findByActiveTrue();
        if (type == null) {
            return activePrograms;
        }
        return activePrograms.stream()
                .filter(p -> p.getAllowedAdmissionTypes() == null
                        || p.getAllowedAdmissionTypes().isEmpty()
                        || p.getAllowedAdmissionTypes().contains(type))
                .collect(Collectors.toList());
    }

    public List<Enrollment> getPendingPaymentEnrollments() {
        return enrollmentRepository.findByStatus(EnrollmentStatus.INVOICE_GENERATED);
    }

    public List<Subject> getNextSemesterSubjects(UUID studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByCreatedAtDesc(studentId);
        Enrollment activeEnrollment = enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No active enrollment found for student: " + studentId));
        AcademicProgram program = getProgramById(activeEnrollment.getProgramId());
        int currentSemester = activeEnrollment.getEntrySemester() != null ? activeEnrollment.getEntrySemester() : 1;
        int nextSemester = Math.min(currentSemester + 1, program.getTotalSemesters() != null ? program.getTotalSemesters() : currentSemester + 1);
        return subjectRepository.findByProgramIdAndSemesterNumberAndActiveTrue(activeEnrollment.getProgramId(), nextSemester);
    }

    public Enrollment registerNextSemester(UUID enrollmentId, Set<UUID> subjectIds) {
        Enrollment enrollment = getEnrollmentById(enrollmentId);
        int totalCredits = subjectIds.stream()
                .mapToInt(subjectId -> subjectRepository.findById(subjectId)
                        .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId))
                        .getCreditHours())
                .sum();
        Set<Subject> subjects = new HashSet<>(subjectRepository.findAllById(subjectIds));
        enrollment.setSubjects(subjects);
        enrollment.setStatus(EnrollmentStatus.SUBJECTS_CONFIRMED);
        enrollment = enrollmentRepository.save(enrollment);
        enrollment.setInvoiceNumber("INV-" + System.currentTimeMillis());
        enrollment.setStatus(EnrollmentStatus.INVOICE_GENERATED);
        return enrollmentRepository.save(enrollment);
    }

    public TransferCreditEvaluation submitTransferCredits(UUID studentId, String priorInstitution, int totalCreditsClaimed, String transcriptFileUrl) {
        TransferCreditEvaluation evaluation = TransferCreditEvaluation.builder()
                .studentId(studentId)
                .priorInstitution(priorInstitution)
                .totalCreditsClaimed(totalCreditsClaimed)
                .transcriptFileUrl(transcriptFileUrl)
                .status("PENDING")
                .creditsApproved(0)
                .build();
        return transferCreditEvaluationRepository.save(evaluation);
    }

    public List<TransferCreditEvaluation> getTransferCreditsByStudent(UUID studentId) {
        return transferCreditEvaluationRepository.findByStudentId(studentId);
    }

    public List<TransferCreditEvaluation> getPendingTransferEvaluations() {
        return transferCreditEvaluationRepository.findByStatus("PENDING");
    }

    public TransferCreditEvaluation getTransferCreditById(UUID id) {
        return transferCreditEvaluationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transfer credit evaluation not found: " + id));
    }

    public TransferCreditEvaluation approveTransferCredits(UUID id, UUID adminId, int approvedCredits, String remarks) {
        TransferCreditEvaluation evaluation = getTransferCreditById(id);
        evaluation.approve(adminId, approvedCredits, remarks);
        return transferCreditEvaluationRepository.save(evaluation);
    }

    public TransferCreditEvaluation rejectTransferCredits(UUID id, UUID adminId, String remarks) {
        TransferCreditEvaluation evaluation = getTransferCreditById(id);
        evaluation.reject(adminId, remarks);
        return transferCreditEvaluationRepository.save(evaluation);
    }
}
