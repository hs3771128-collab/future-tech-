package com.futuretech.finance.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.finance.api.dto.*;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.utils.SecurityUtils;
import com.futuretech.shared.utils.StudentOwnershipChecker;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/finance")
public class FinanceRestController {

    private final FinanceService financeService;
    private final UserRepository userRepository;
    private final StudentService studentService;
    private final AcademicsService academicsService;
    private final StudentOwnershipChecker ownershipChecker;
    private static final Logger log = LoggerFactory.getLogger(FinanceRestController.class);

    public FinanceRestController(
            FinanceService financeService,
            UserRepository userRepository,
            StudentService studentService,
            AcademicsService academicsService,
            StudentOwnershipChecker ownershipChecker) {
        this.financeService = financeService;
        this.userRepository = userRepository;
        this.studentService = studentService;
        this.academicsService = academicsService;
        this.ownershipChecker = ownershipChecker;
    }

    private void checkOwnership(UUID studentId) {
        ownershipChecker.requireOwnership(studentId, "finance:write");
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> createInvoice(@Valid @RequestBody FeeInvoiceCreateRequest request) {
        FeeInvoice invoice = mapToInvoiceEntity(request);
        FeeInvoice saved = financeService.createInvoice(invoice);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<FeeInvoiceDTO>success("Invoice created successfully", mapToInvoiceDTO(saved)));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAuthority('finance:read')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> getInvoiceById(@PathVariable UUID id) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        checkOwnership(invoice.getStudentId());
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Invoice retrieved successfully", mapToInvoiceDTO(invoice)));
    }

    @GetMapping("/invoices/student/{studentId}")
    @PreAuthorize("hasAuthority('finance:read')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getInvoicesByStudent(@PathVariable UUID studentId) {
        checkOwnership(studentId);
        List<FeeInvoice> invoices = financeService.getInvoicesByStudent(studentId);
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @GetMapping("/invoices/enrollment/{enrollmentId}")
    @PreAuthorize("hasAuthority('finance:read')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getInvoicesByEnrollment(@PathVariable UUID enrollmentId) {
        if (!SecurityUtils.hasAnyAuthority("finance:write")) {
            com.futuretech.academics.domain.Enrollment enrollment = academicsService.getEnrollmentById(enrollmentId);
            checkOwnership(enrollment.getStudentId());
        }
        List<FeeInvoice> invoices = financeService.getInvoicesByEnrollment(enrollmentId);
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @PostMapping("/invoices/{id}/pay")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> markAsPaid(
            @PathVariable UUID id,
            @RequestParam String paymentReference) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        checkOwnership(invoice.getStudentId());
        FeeInvoice updatedInvoice = financeService.markAsPaid(id, paymentReference);
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Payment marked as paid successfully", mapToInvoiceDTO(updatedInvoice)));
    }

    @PostMapping("/payments/submit")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> submitPayment(@Valid @RequestBody PaymentSubmissionRequest request) {
        FeeInvoice invoice = financeService.getInvoiceById(request.invoiceId());
        checkOwnership(invoice.getStudentId());
        FeeInvoice updatedInvoice = financeService.markAsPaid(request.invoiceId(), request.paymentReference());
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Payment submitted successfully", mapToInvoiceDTO(updatedInvoice)));
    }

    @PutMapping("/invoices/{id}")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> updateInvoice(
            @PathVariable UUID id,
            @Valid @RequestBody FeeInvoiceUpdateRequest request) {
        FeeInvoice invoiceDetails = new FeeInvoice();
        invoiceDetails.setTotalAmount(request.totalAmount());
        invoiceDetails.setDueDate(request.dueDate());
        FeeInvoice invoice = financeService.updateInvoice(id, invoiceDetails);
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Invoice updated successfully", mapToInvoiceDTO(invoice)));
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getAllInvoices() {
        List<FeeInvoice> invoices = financeService.getAllInvoices();
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @GetMapping("/invoices/{id}/receipt")
    @PreAuthorize("hasAuthority('finance:read')")
    public ResponseEntity<?> downloadReceipt(@PathVariable UUID id) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        
        // Try invoice's own receipt URL first (semester invoices)
        if (invoice.getReceiptUrl() != null && !invoice.getReceiptUrl().isBlank() && !invoice.getReceiptUrl().equals("ADMIN_SIMULATED")) {
            String filename = invoice.getReceiptUrl().substring(invoice.getReceiptUrl().lastIndexOf('/') + 1);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header("Location", "/api/uploads/files/" + filename)
                    .build();
        }

        // Fallback: enrollment-linked receipt
        if (invoice.getEnrollmentId() != null) {
            try {
                com.futuretech.academics.domain.Enrollment enrollment = academicsService.getEnrollmentById(invoice.getEnrollmentId());
                if (enrollment.getReceiptUrl() != null && !enrollment.getReceiptUrl().isBlank() && !enrollment.getReceiptUrl().equals("ADMIN_SIMULATED")) {
                    String filename = enrollment.getReceiptUrl().substring(enrollment.getReceiptUrl().lastIndexOf('/') + 1);
                    return ResponseEntity.status(HttpStatus.FOUND)
                            .header("Location", "/api/uploads/files/" + filename)
                            .build();
                }
            } catch (Exception e) {
                log.warn("Failed to resolve enrollment-linked receipt for invoice {}: {}", id, e.getMessage());
            }
        }
        // No receipt file — redirect to printable HTML receipt view
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", "/admin/fee-receipt/" + id)
                .build();
    }

    @GetMapping("/invoices/pending")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getPendingInvoices() {
        List<FeeInvoice> invoices = financeService.getPendingInvoices();
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Pending invoices retrieved successfully", dtos));
    }

    @GetMapping("/invoices/semester-pending-verification")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getSemesterPaymentsPendingVerification() {
        List<FeeInvoice> invoices = financeService.getInvoicesByPaymentStatus("PAYMENT_SUBMITTED");
        List<FeeInvoiceDTO> dtos = invoices.stream()
                .filter(inv -> inv.getEnrollmentId() == null)
                .map(this::mapToInvoiceDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success(
                "Semester payments pending verification retrieved successfully", dtos));
    }

    @PostMapping("/invoices/{id}/submit-payment")
    @PreAuthorize("hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> submitSemesterPayment(
            @PathVariable UUID id,
            @Valid @RequestBody SemesterPaymentRequest request) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        checkOwnership(invoice.getStudentId());
        FeeInvoice updated = financeService.submitPaymentProof(
                id, request.paymentMethod(), request.transactionId(), request.receiptUrl());
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success(
                "Payment proof submitted successfully", mapToInvoiceDTO(updated)));
    }

    @PostMapping("/invoices/{id}/approve-payment")
    @PreAuthorize("hasAuthority('finance:write')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> approveSemesterPayment(@PathVariable UUID id) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        String email = SecurityUtils.getCurrentUsername();
        UUID adminId = null;
        try {
            com.futuretech.auth.domain.User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (user != null) adminId = user.getId();
        } catch (Exception e) {
            log.warn("Failed to resolve admin user for approval of invoice {}: {}", id, e.getMessage());
        }
        FeeInvoice updated = financeService.approveSemesterPayment(id, adminId);
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success(
                "Semester payment approved successfully", mapToInvoiceDTO(updated)));
    }

    private FeeInvoiceDTO mapToInvoiceDTO(FeeInvoice invoice) {
        String studentName = null;
        String studentRollNumber = null;
        try {
            Student student = studentService.getStudentById(invoice.getStudentId());
            if (student != null) {
                studentName = student.getName();
                studentRollNumber = student.getRollNumber();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve student name for invoice {}: {}", invoice.getId(), e.getMessage());
        }
        String programName = null;
        Integer semester = invoice.getSemesterNumber();
        if (invoice.getEnrollmentId() != null) {
            try {
                com.futuretech.academics.domain.Enrollment enrollment = academicsService.getEnrollmentById(invoice.getEnrollmentId());
                if (enrollment != null) {
                    semester = enrollment.getEntrySemester();
                    com.futuretech.academics.domain.AcademicProgram program = academicsService.getProgramById(enrollment.getProgramId());
                    if (program != null) {
                        programName = program.getProgramName();
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to resolve enrollment/program for invoice {}: {}", invoice.getId(), e.getMessage());
            }
        } else {
            // Semester invoice — get program from student
            try {
                com.futuretech.student.domain.Student student = studentService.getStudentById(invoice.getStudentId());
                if (student != null && student.getAdmittedProgramId() != null) {
                    com.futuretech.academics.domain.AcademicProgram program = academicsService.getProgramById(student.getAdmittedProgramId());
                    if (program != null) {
                        programName = program.getProgramName();
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to resolve program from student for invoice {}: {}", invoice.getId(), e.getMessage());
            }
        }

        return new FeeInvoiceDTO(
                invoice.getId(),
                invoice.getStudentId(),
                invoice.getEnrollmentId(),
                invoice.getInvoiceNumber(),
                invoice.getDescription(),
                invoice.getTotalAmount(),
                invoice.getPaidAmount(),
                invoice.getPaymentStatus(),
                invoice.getPaymentReference(),
                invoice.getPaymentDate() != null ? invoice.getPaymentDate().atStartOfDay() : null,
                invoice.getDueDate() != null ? invoice.getDueDate().atStartOfDay() : null,
                invoice.getCreatedAt(),
                studentName,
                studentRollNumber,
                programName,
                semester
        );
    }

    private FeeInvoice mapToInvoiceEntity(FeeInvoiceCreateRequest request) {
        FeeInvoice invoice = new FeeInvoice();
        try {
            invoice.setStudentId(UUID.fromString(request.studentId()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid student ID format: " + request.studentId());
        }
        
        // Handle optional enrollmentId
        if (request.enrollmentId() != null && !request.enrollmentId().isBlank()) {
            try {
                invoice.setEnrollmentId(UUID.fromString(request.enrollmentId()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid enrollment ID format: " + request.enrollmentId());
            }
        }
        
        invoice.setInvoiceNumber(request.invoiceNumber());
        invoice.setDescription(request.description());
        invoice.setTotalAmount(request.totalAmount());
        invoice.setDueDate(request.dueDate());
        invoice.setPaymentStatus("PENDING");
        return invoice;
    }
}
