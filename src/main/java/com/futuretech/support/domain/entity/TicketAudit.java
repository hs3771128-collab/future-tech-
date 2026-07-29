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
@Table(name = "support_ticket_audit")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketAudit {

    @Id
    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(name = "old_status", length = 20)
    private String oldStatus;

    @Column(name = "new_status", length = 20)
    private String newStatus;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "changed_by")
    private UUID changedBy;

    @Column(name = "audit_comment", length = 500)
    private String comment;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
