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
@Table(name = "support_ticket_sla")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketSla {

    @Id
    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "sla_policy_id", nullable = false)
    private UUID slaPolicyId;

    private LocalDateTime respondedAt;

    private LocalDateTime resolvedAt;

    @Column(name = "breached_response")
    private boolean breachedResponse;

    @Column(name = "breached_resolution")
    private boolean breachedResolution;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
