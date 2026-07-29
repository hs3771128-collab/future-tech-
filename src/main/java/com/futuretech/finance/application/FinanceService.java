package com.futuretech.finance.application;

import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.finance.infrastructure.persistence.FeeInvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FinanceService {

    private final FeeInvoiceRepository invoiceRepository;

    public FinanceService(FeeInvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }
    
    /**
     * Helper method to convert String ID to UUID with validation
     */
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

    public FeeInvoice createInvoice(FeeInvoice invoice) {
        invoice.setInvoiceNumber("INV-" + System.currentTimeMillis());
        invoice.setCreatedAt(LocalDateTime.now());
        return invoiceRepository.save(invoice);
    }

    public FeeInvoice getInvoiceById(UUID id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + id));
    }

    public List<FeeInvoice> getInvoicesByStudent(UUID studentId) {
        return invoiceRepository.findByStudentId(studentId);
    }

    public List<FeeInvoice> getInvoicesByEnrollment(UUID enrollmentId) {
        return invoiceRepository.findByEnrollmentId(enrollmentId);
    }

    public FeeInvoice markAsPaid(UUID invoiceId, String paymentReference) {
        FeeInvoice invoice = getInvoiceById(invoiceId);
        invoice.setPaidAmount(invoice.getTotalAmount());
        invoice.setPaymentStatus("PAID");
        invoice.setPaymentDate(LocalDate.from(LocalDateTime.now()));
        invoice.setPaymentReference(paymentReference);
        return invoiceRepository.save(invoice);
    }

    public FeeInvoice updateInvoice(UUID id, FeeInvoice invoiceDetails) {
        FeeInvoice invoice = getInvoiceById(id);
        invoice.setTotalAmount(invoiceDetails.getTotalAmount());
        invoice.setDueDate(invoiceDetails.getDueDate());
        return invoiceRepository.save(invoice);
    }

    public List<FeeInvoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    public List<FeeInvoice> getPendingInvoices() {
        return invoiceRepository.findByPaymentStatus("PENDING");
    }

    public List<FeeInvoice> getInvoicesByPaymentStatus(String status) {
        return invoiceRepository.findByPaymentStatus(status);
    }

    public FeeInvoice submitPaymentProof(UUID invoiceId, String paymentMethod, String transactionId, String receiptUrl) {
        FeeInvoice invoice = getInvoiceById(invoiceId);
        invoice.setPaymentMethod(paymentMethod);
        invoice.setTransactionId(transactionId);
        invoice.setReceiptUrl(receiptUrl);
        invoice.setPaymentStatus("PAYMENT_SUBMITTED");
        return invoiceRepository.save(invoice);
    }

    public FeeInvoice approveSemesterPayment(UUID invoiceId, UUID approvedBy) {
        FeeInvoice invoice = getInvoiceById(invoiceId);
        invoice.setPaidAmount(invoice.getTotalAmount());
        invoice.setPaymentStatus("PAID");
        invoice.setPaymentDate(LocalDate.now());
        return invoiceRepository.save(invoice);
    }

    public List<FeeInvoice> getInvoiceDTOsByStudent(UUID id) {

        return invoiceRepository.findByStudentId(id);
    }
}
