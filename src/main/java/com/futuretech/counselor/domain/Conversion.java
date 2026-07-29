package com.futuretech.counselor.domain;

import com.futuretech.auth.domain.User;
import com.futuretech.generator.domain.Lead;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "conversions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id", nullable = false, unique = true)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counselor_id", nullable = false)
    private User counselor;

    @Column(name = "admission_date", nullable = false)
    private LocalDate admissionDate;

    @Column(name = "program_enrolled", length = 200)
    private String programEnrolled;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_status", length = 20)
    private FeeStatus feeStatus;

    @Column(name = "admission_fee", precision = 12, scale = 2)
    private BigDecimal admissionFee;

    @Column(length = 500)
    private String remarks;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum FeeStatus {
        PAID, PARTIAL, PENDING
    }
}
