package com.futuretech.support.domain.entity;

import com.futuretech.shared.infrastructure.persistence.LenientUuidConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "support_sla_policies")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlaPolicy {

    @Id
    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(nullable = false, length = 10)
    private String priority;

    @Column(name = "response_hours", nullable = false)
    private int responseHours;

    @Column(name = "resolution_hours", nullable = false)
    private int resolutionHours;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
