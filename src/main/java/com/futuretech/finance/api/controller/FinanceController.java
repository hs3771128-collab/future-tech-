package com.futuretech.finance.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.finance.api.dto.FeeInvoiceDTO;
import com.futuretech.finance.api.dto.FeeInvoiceCreateRequest;
import com.futuretech.finance.api.dto.FeeInvoiceUpdateRequest;
import com.futuretech.finance.api.dto.PaymentSubmissionRequest;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> createInvoice(@Valid @RequestBody FeeInvoiceCreateRequest request) {
        FeeInvoice invoice = mapToInvoiceEntity(request);
        FeeInvoice saved = financeService.createInvoice(invoice);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<FeeInvoiceDTO>success("Invoice created successfully", mapToInvoiceDTO(saved)));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> getInvoiceById(@PathVariable UUID id) {
        FeeInvoice invoice = financeService.getInvoiceById(id);
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Invoice retrieved successfully", mapToInvoiceDTO(invoice)));
    }

    @GetMapping("/invoices/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getInvoicesByStudent(@PathVariable UUID studentId) {
        List<FeeInvoice> invoices = financeService.getInvoicesByStudent(studentId);
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @GetMapping("/invoices/enrollment/{enrollmentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getInvoicesByEnrollment(@PathVariable UUID enrollmentId) {
        List<FeeInvoice> invoices = financeService.getInvoicesByEnrollment(enrollmentId);
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @PostMapping("/invoices/{id}/pay")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> markAsPaid(
            @PathVariable UUID id,
            @RequestParam String paymentReference) {
        FeeInvoice invoice = financeService.markAsPaid(id, paymentReference);
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Payment marked as paid successfully", mapToInvoiceDTO(invoice)));
    }

    @PostMapping("/payments/submit")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<FeeInvoiceDTO>> submitPayment(@Valid @RequestBody PaymentSubmissionRequest request) {
        FeeInvoice invoice = financeService.markAsPaid(request.invoiceId(), request.paymentReference());
        return ResponseEntity.ok(ApiResponse.<FeeInvoiceDTO>success("Payment submitted successfully", mapToInvoiceDTO(invoice)));
    }

    @PutMapping("/invoices/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF')")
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
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getAllInvoices() {
        List<FeeInvoice> invoices = financeService.getAllInvoices();
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Invoices retrieved successfully", dtos));
    }

    @GetMapping("/invoices/pending")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<List<FeeInvoiceDTO>>> getPendingInvoices() {
        List<FeeInvoice> invoices = financeService.getPendingInvoices();
        List<FeeInvoiceDTO> dtos = invoices.stream().map(this::mapToInvoiceDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<FeeInvoiceDTO>>success("Pending invoices retrieved successfully", dtos));
    }

    private FeeInvoiceDTO mapToInvoiceDTO(FeeInvoice invoice) {
        return new FeeInvoiceDTO(
            invoice.getId(),
            invoice.getStudentId(),
            invoice.getEnrollmentId(),
            invoice.getInvoiceNumber(),
            invoice.getTotalAmount(),
            invoice.getPaidAmount(),
            invoice.getPaymentStatus(),
            invoice.getDueDate(),
            invoice.getPaymentReference(),
            invoice.getPaymentDate(),
            invoice.getCreatedAt()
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
