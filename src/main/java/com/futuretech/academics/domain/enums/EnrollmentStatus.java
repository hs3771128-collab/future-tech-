package com.futuretech.academics.domain.enums;

/**
 * Simplified enrollment status flow (7 steps + 1 rejection state)
 * Each status represents a clear stage in the enrollment process
 */
public enum EnrollmentStatus {
    INITIATED,              // Student started enrollment, filled basic info
    ELIGIBILITY_VERIFIED,   // System verified student meets requirements
    SUBJECTS_CONFIRMED,     // Student selected and confirmed subjects
    INVOICE_GENERATED,      // Fee challan created, awaiting payment
    PAYMENT_SUBMITTED,      // Student uploaded payment proof
    PAYMENT_VERIFIED,       // Admin verified payment is valid
    ACTIVE,                 // Enrollment is active, student can attend classes
    REJECTED                // Payment rejected by admin
}
