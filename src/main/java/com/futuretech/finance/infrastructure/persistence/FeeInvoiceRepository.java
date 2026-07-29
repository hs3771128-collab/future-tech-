package com.futuretech.finance.infrastructure.persistence;

import com.futuretech.finance.domain.FeeInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FeeInvoiceRepository extends JpaRepository<FeeInvoice, UUID> {
    Optional<FeeInvoice> findByInvoiceNumber(String invoiceNumber);
    List<FeeInvoice> findByStudentId(UUID studentId);
    List<FeeInvoice> findByPaymentStatus(String paymentStatus);

    List<FeeInvoice> findByEnrollmentId(UUID enrollmentId);
    List<FeeInvoice> findByStudentIdAndSemesterNumber(UUID studentId, Integer semesterNumber);
    long countByInvoiceNumberStartingWith(String prefix);
}
