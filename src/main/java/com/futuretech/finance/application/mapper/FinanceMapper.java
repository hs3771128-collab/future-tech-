package com.futuretech.finance.application.mapper;

import com.futuretech.finance.api.dto.FeeInvoiceCreateRequest;
import com.futuretech.finance.api.dto.FeeInvoiceDTO;
import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.student.application.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public final class FinanceMapper {

    private static final Logger log = LoggerFactory.getLogger(FinanceMapper.class);

    private FinanceMapper() {}

    public static FeeInvoiceDTO toDTO(FeeInvoice invoice, StudentService studentService, AcademicsService academicsService) {
        String studentName = null;
        String studentRollNumber = null;
        try {
            var student = studentService.getStudentById(invoice.getStudentId());
            if (student != null) {
                studentName = student.getName();
                studentRollNumber = student.getRollNumber();
            }
        } catch (Exception e) {
            log.warn("Failed to resolve student for invoice {}: {}", invoice.getId(), e.getMessage());
        }

        String programName = null;
        Integer semester = invoice.getSemesterNumber();
        if (invoice.getEnrollmentId() != null) {
            try {
                var enrollment = academicsService.getEnrollmentById(invoice.getEnrollmentId());
                if (enrollment != null) {
                    semester = enrollment.getEntrySemester();
                    var program = academicsService.getProgramById(enrollment.getProgramId());
                    if (program != null) {
                        programName = program.getProgramName();
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to resolve enrollment/program for invoice {}: {}", invoice.getId(), e.getMessage());
            }
        } else {
            try {
                var student = studentService.getStudentById(invoice.getStudentId());
                if (student != null && student.getAdmittedProgramId() != null) {
                    var program = academicsService.getProgramById(student.getAdmittedProgramId());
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

    public static FeeInvoice toEntity(FeeInvoiceCreateRequest request) {
        FeeInvoice invoice = new FeeInvoice();
        try {
            invoice.setStudentId(UUID.fromString(request.studentId()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid student ID format: " + request.studentId());
        }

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
